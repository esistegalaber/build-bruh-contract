package com.egalaber.buildbruh.contract

import groovy.yaml.YamlSlurper
import spock.lang.Specification

/**
 * The content rules of the API contract ({@code openapi/build-bruh-api.yaml}): credentials, error responses, names,
 * and the descriptions of the free JSON {@code data}.
 */
class ContractContentSpec extends Specification {

    private static final String CONTRACT = '/openapi/build-bruh-api.yaml'

    // TC1
    def "The contract declares a Team's token, or the session with the Team's header, as credentials"() {
        given:
        Map contract = contract()
        Map schemes = contract.components.securitySchemes as Map
        Map bearer = schemes?.bearerToken as Map
        Map session = schemes?.session as Map
        Map team = schemes?.team as Map
        List security = contract.security as List

        expect:
        bearer?.subMap(['type', 'scheme']) == [type: 'http', scheme: 'bearer']
        session?.subMap(['type', 'in', 'name']) == [type: 'apiKey', in: 'cookie', name: 'JSESSIONID']
        team?.subMap(['type', 'in', 'name']) == [type: 'apiKey', in: 'header', name: 'X-Build-Bruh-Team']

        and: 'a token alone, or the session together with the Team'
        security == [[bearerToken: []], [session: [], team: []]]
    }

    // TC2
    def "Every operation requires a credential, none opts out"() {
        given:
        Map contract = contract()
        Set<String> operations = operationsByName(contract).keySet()
        Set<String> optedOut = operationsByName(contract).findAll { it.value.containsKey('security') }.keySet()
        List topLevel = contract.security as List

        expect: 'the operations are found, and none has a security block of its own'
        operations.size() == 27
        optedOut == [] as Set

        and: 'so each one inherits the top-level requirement, which is not empty'
        topLevel != null
        !topLevel.isEmpty()
    }

    // TC3
    def "Every operation documents 401 with an IExceptionInfo body, and the description names it"() {
        given:
        Map contract = contract()
        Set<String> without401 = operationsByName(contract).findAll {
            it.value.responses['401'] != ['$ref': '#/components/responses/Unauthorized']
        }.keySet()
        Map unauthorizedSchema = contract.components.responses?.Unauthorized?.content?.get('application/json')?.schema as Map
        String description = contract.info.description

        expect: 'every operation references the shared 401 response'
        without401 == [] as Set

        and: 'which is an IExceptionInfo as JSON'
        unauthorizedSchema == ['$ref': '#/components/schemas/IExceptionInfo']

        and: 'the description names the error'
        description.contains('401 (`unauthorized`)')
    }

    // TC4
    def "Every POST, PUT and DELETE operation lists the 409 Conflict response, which is an IExceptionInfo as JSON"() {
        given:
        Map contract = contract()
        Map writes = operationsByName(contract).findAll { it.key.split(' ')[0] in ['POST', 'PUT', 'DELETE'] }
        Set<String> without409 = writes.findAll {
            it.value.responses['409'] != ['$ref': '#/components/responses/Conflict']
        }.keySet()
        Map conflictSchema = contract.components.responses?.Conflict?.content?.get('application/json')?.schema as Map

        expect: 'the write operations are found'
        writes.size() > 10

        and: 'every one of them references the shared 409 response'
        without409 == [] as Set

        and: 'which is an IExceptionInfo as JSON'
        conflictSchema == ['$ref': '#/components/schemas/IExceptionInfo']
    }

    // TC5
    def "No path, schema, parameter, tag or property of the contract has a name with label in it"() {
        given:
        Map contract = contract()
        List<String> names = []
        names.addAll(contract.paths.keySet())
        names.addAll(contract.components.schemas.keySet())
        names.addAll((contract.components.parameters ?: [:]).keySet())
        names.addAll(parameterNames(contract))
        names.addAll(tagNames(contract))
        names.addAll(propertyNames(contract))

        expect: 'names of each kind were found, so the walk did look at the contract'
        names.containsAll(['/api/v1/builds/search', 'IBuild', 'IBuildSearch', 'buildNumber', 'project'])
        names.size() > 100

        and: 'none of them mentions labels, in any case'
        names.findAll { it.toLowerCase().contains('label') } == []
    }

    // TC6
    def "#schema has a data property: a free JSON object"() {
        given:
        Map schemas = contract().components.schemas as Map
        Map properties = schemas[schema]?.get('properties') as Map
        Map data = properties?.get('data') as Map

        expect: 'the schema is there, and has properties'
        properties?.containsKey('id') || properties?.containsKey('project') || properties?.containsKey('serverName')

        and: 'one of them is data'
        data?.type == 'object'
        data?.additionalProperties == true

        where:
        schema << ['IBuild', 'IDeployment', 'IBuildSearch', 'IDeploymentSearch', 'IBuildTemplate']
    }

    // TC7
    def "createBuild, createDeployment and saveBuildSet document 400, and the data descriptions of IBuild, IDeployment and IBuildTemplate name 64 KiB"() {
        given:
        Map contract = contract()
        Map operations = operationsByName(contract).values().collectEntries { Map operation -> [(operation.operationId): operation] }
        Map schemas = contract.components.schemas as Map

        expect: 'the 3 operations document 400'
        ['createBuild', 'createDeployment', 'saveBuildSet'].collectEntries { String id ->
            [(id): operations[id]?.responses?.get('400') != null]
        } == [createBuild: true, createDeployment: true, saveBuildSet: true]

        and: 'the data description of each of the 3 schemas names the limit'
        ['IBuild', 'IDeployment', 'IBuildTemplate'].collectEntries { String schema ->
            [(schema): ((schemas[schema]?.get('properties') as Map)?.get('data') as Map)?.get('description')?.toString()?.contains('64 KiB')]
        } == [IBuild: true, IDeployment: true, IBuildTemplate: true]
    }

    // TC8
    def "The data descriptions of IBuildSearch and IBuildTemplate say contains, at any depth, exact values"() {
        given:
        Map schemas = contract().components.schemas as Map

        expect:
        ['IBuildSearch', 'IBuildTemplate'].collectEntries { String schema ->
            String description = (((schemas[schema]?.get('properties') as Map)?.get('data') as Map)?.get('description') ?: '')
                    .toString().toLowerCase()
            [(schema): ['contains', 'at any depth', 'exact values'].findAll { !description.contains(it) }]
        } == [IBuildSearch: [], IBuildTemplate: []]
    }

    // TC8
    def "The data description of IDeploymentSearch and the searchDeployments description say contains, at any depth, exact values"() {
        given:
        Map contract = contract()
        Map schemas = contract.components.schemas as Map
        Map operation = operationsByName(contract).values().find { it.operationId == 'searchDeployments' } as Map
        String dataDescription = (((schemas['IDeploymentSearch']?.get('properties') as Map)?.get('data') as Map)?.get('description') ?: '')
                .toString().toLowerCase()
        String operationDescription = (operation?.description ?: '').toString().toLowerCase()

        expect: 'the operation is found'
        operation != null

        and:
        ['contains', 'at any depth', 'exact values'].findAll { !dataDescription.contains(it) } == []

        and:
        ['contains', 'exact values'].findAll { !operationDescription.contains(it) } == []
    }

    // TC9
    def "#name lists 400, 404 and 409, and its description states the null and array rules"() {
        given:
        Map operation = operationsByName(contract())[name]
        Map responses = operation?.responses as Map
        String description = (operation?.description ?: '').toString().toLowerCase()

        expect: 'the operation is found'
        operation != null

        and: 'it lists the three responses, the shared ones'
        responses?.get('400') == ['$ref': '#/components/responses/InvalidRequest']
        responses?.get('404') == ['$ref': '#/components/responses/NotFound']
        responses?.get('409') == ['$ref': '#/components/responses/Conflict']

        and: 'the description names the null rule and the array rule'
        description.contains('null')
        description.contains('array')

        where:
        name << ['POST /api/v1/builds/merge-data/{buildId}', 'POST /api/v1/deployments/merge-data-to-builds/{deploymentId}']
    }

    private static Map contract() {
        new YamlSlurper().parseText(contractText()) as Map
    }

    /** {@code METHOD /path} to the operation, for every operation of the contract. */
    private static Map<String, Map> operationsByName(Map contract) {
        Map<String, Map> result = [:]
        contract.paths.each { String path, Map operations ->
            operations.each { String method, Map operation ->
                result["${method.toUpperCase()} ${path}".toString()] = operation
            }
        }
        result
    }

    /** The name of every parameter, inline in an operation or a path, and under components. */
    private static List<String> parameterNames(Map contract) {
        List<String> names = []
        walk(contract) { Map node ->
            if (node.parameters instanceof List) {
                node.parameters.each { if (it instanceof Map && it.name) names << it.name.toString() }
            }
        }
        (contract.components.parameters ?: [:]).values().each { if (it.name) names << it.name.toString() }
        names
    }

    /** The tags of the contract and the tags of every operation. */
    private static List<String> tagNames(Map contract) {
        List<String> names = (contract.tags ?: []).collect { it.name.toString() }
        operationsByName(contract).values().each { Map operation -> names.addAll((operation.tags ?: []) as List<String>) }
        names
    }

    /** The name of every property of every schema, at any depth. */
    private static List<String> propertyNames(Map contract) {
        List<String> names = []
        walk(contract) { Map node ->
            Object properties = node.get('properties')
            if (properties instanceof Map) {
                names.addAll(properties.keySet())
            }
        }
        names
    }

    /** Calls {@code visit} for every map in the tree of {@code node}. */
    private static void walk(Object node, Closure visit) {
        if (node instanceof Map) {
            visit(node)
            node.values().each { walk(it, visit) }
        } else if (node instanceof List) {
            node.each { walk(it, visit) }
        }
    }

    private static String contractText() {
        ContractContentSpec.getResource(CONTRACT).text
    }
}
