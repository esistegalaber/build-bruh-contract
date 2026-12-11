package com.egalaber.buildbruh.contract

import java.util.regex.Pattern

/**
 * The version check ContractVersionSpec tests: the project version of a build is the contract's info.version
 * (a release) or its release candidate info.version-rc.N with N >= 1 (a pre-release). Nothing else passes.
 */
class ContractVersion {

    private static final Pattern RC = ~/-rc\.[1-9][0-9]*/

    static boolean accepts(String infoVersion, String projectVersion) {
        if (!infoVersion || !projectVersion) {
            return false
        }
        if (projectVersion == infoVersion) {
            return true
        }
        if (!projectVersion.startsWith(infoVersion)) {
            return false
        }
        RC.matcher(projectVersion.substring(infoVersion.length())).matches()
    }
}
