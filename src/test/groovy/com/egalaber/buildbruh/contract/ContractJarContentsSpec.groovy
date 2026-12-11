package com.egalaber.buildbruh.contract

import groovy.yaml.YamlSlurper
import spock.lang.Specification

class ContractJarContentsSpec extends Specification {

    // TC2
    def "both contracts are on the classpath and parse as OpenAPI 3 documents"() {
        given: "the contract at its path in the jar"
        def resource = getClass().getResource("/$path")

        expect: "it exists"
        resource != null

        and: "it is an OpenAPI 3 document with paths"
        def document = new YamlSlurper().parseText(resource.text)
        document.openapi.toString().startsWith('3.')
        document.paths

        where:
        path << ['openapi/build-bruh-api.yaml', 'auth-openapi/build-bruh-user.yaml']
    }
}
