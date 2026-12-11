package com.egalaber.buildbruh.contract

import groovy.yaml.YamlSlurper
import spock.lang.Specification

class ContractVersionSpec extends Specification {

    // TC1
    def "info.version of build-bruh-api.yaml equals the project version"() {
        given: "the project version the build passes to the spec"
        def projectVersion = System.getProperty('contract.project.version')

        and: "the API contract on the classpath"
        def contract = getClass().getResource('/openapi/build-bruh-api.yaml')

        expect: "the build passed a real version, not an unresolved placeholder"
        projectVersion
        !projectVersion.contains('${')

        and: "the contract exists"
        contract != null

        and: "its info.version is the project version"
        new YamlSlurper().parseText(contract.text).info.version == projectVersion
    }
}
