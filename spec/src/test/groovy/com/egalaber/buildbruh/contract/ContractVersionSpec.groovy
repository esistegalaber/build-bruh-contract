package com.egalaber.buildbruh.contract

import groovy.yaml.YamlSlurper
import spock.lang.Specification

class ContractVersionSpec extends Specification {

    // TC1: the project version may be info.version or its release candidate -rc.N, nothing else
    def "the version check accepts the project version of the release and its rc versions only"() {
        expect:
        ContractVersion.accepts(infoVersion, projectVersion) == accepted

        where:
        infoVersion | projectVersion || accepted
        '1.0.0'     | '1.0.0'        || true
        '1.0.0'     | '1.0.0-rc.1'   || true
        '1.0.0'     | '1.1.0-rc.1'   || false
        '1.0.0'     | '1.0.0-beta'   || false
    }

    // TC1: the build's own project version, as passed by the build, passes the check against the contract
    def "info.version of build-bruh-api.yaml passes the version check against the project version"() {
        given: "the project version the build passes to the spec"
        def projectVersion = System.getProperty('contract.project.version')

        and: "the API contract on the classpath"
        def contract = getClass().getResource('/openapi/build-bruh-api.yaml')

        expect: "the build passed a real version, not an unresolved placeholder"
        projectVersion
        !projectVersion.contains('${')

        and: "the contract exists"
        contract != null

        and: "the check accepts the project version"
        ContractVersion.accepts(new YamlSlurper().parseText(contract.text).info.version.toString(), projectVersion)
    }
}
