/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.installer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
class AdbInstallResultTest {
    @Test fun requiresShellIdentityNotAnUnprivilegedUid() {
        AdbInstallResult.requireShell("uid=2000(shell) gid=2000(shell)")
        AdbInstallResult.requireShell("uid=0(root) gid=0(root)")
        assertThrows(IllegalStateException::class.java) {
            AdbInstallResult.requireShell("uid=12000(u0_a2000) gid=12000")
        }
    }

    @Test fun sessionMustBeAnExplicitSuccessfulCreation() {
        assertEquals(73, AdbInstallResult.parseSession("Success: created install session [73]"))
        assertNull(AdbInstallResult.parseSession("Failure [73]"))
        assertNull(AdbInstallResult.parseSession("Success: created install session [-1]"))
        assertThrows(IllegalStateException::class.java) {
            AdbInstallResult.requireSuccess("Failure [INSTALL_FAILED_USER_RESTRICTED]")
        }
    }
}
