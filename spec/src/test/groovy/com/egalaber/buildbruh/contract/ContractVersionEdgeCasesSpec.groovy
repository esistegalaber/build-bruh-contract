package com.egalaber.buildbruh.contract

import spock.lang.Specification

class ContractVersionEdgeCasesSpec extends Specification {

    def "only rc numbers from 1 on without leading zeros, directly after the info.version, are accepted"() {
        expect:
        ContractVersion.accepts(infoVersion, projectVersion) == accepted

        where:
        infoVersion | projectVersion || accepted
        '1.0.0'     | '1.0.0-rc.10'  || true
        '1.0.0'     | '1.0.0-rc.0'   || false
        '1.0.0'     | '1.0.0-rc.01'  || false
        '1.0.0'     | '1.0.0-rc.'    || false
        '1.0.0'     | '1.0.0-rc.1.2' || false
        '1.0.0'     | '1.0.0-rc1'    || false
        '1.0.0'     | '1.0.01'       || false
        '1.0.0'     | '1.0'          || false
        '1.0.0'     | '1.0.0 '       || false
        '1.0.0'     | '1.0.0-RC.1'   || false
        '1.0.0'     | '1.0.0-SNAPSHOT' || false
    }

    def "a missing version is not accepted"() {
        expect:
        !ContractVersion.accepts(infoVersion, projectVersion)

        where:
        infoVersion | projectVersion
        null        | '1.0.0'
        '1.0.0'     | null
        ''          | ''
    }
}
