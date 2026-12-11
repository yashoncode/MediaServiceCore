package com.liskovsoft.youtubeapi.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveChatAllMessagesTest {
    @Test fun turnsTopChatIntoLiveChat() {
        // YouTube's own pair from a WEB /next (viewSelector: Top chat, Live chat).
        assertEquals("0ofMyAMWGgAwAYIBDAgBGAAgACgBMAA4AKgBAQ%3D%3D",
            LiveChatApiParams.allMessages("0ofMyAMWGgAwAYIBDAgEGAAgACgBMAA4AKgBAQ%3D%3D"))
    }

    @Test fun keepsTheKeyUrlSafe() {
        // A TV /next key: plain base64's + and / in the answer were refused with a 400.
        assertEquals("0ofMyAOKARpkQ2lrcUp3b1lWVU5SYmpaNldWUmxRbXBSTFZWc1ZtRjFRM2xYWDE5bkVndE1kRmhwVGpOcE5HSXhOQm9hNnFqZHVRRVVDZ3RNZEZocFRqTnBOR0l4Tk9JQkJCb0NDQVVnQVRBQTABggEMCAEYAiAAKAAwADgAiAEBoAG_28Sj_sqYA6gBALIBAA%3D%3D",
            LiveChatApiParams.allMessages("0ofMyAOKARpkQ2lrcUp3b1lWVU5SYmpaNldWUmxRbXBSTFZWc1ZtRjFRM2xYWDE5bkVndE1kRmhwVGpOcE5HSXhOQm9hNnFqZHVRRVVDZ3RNZEZocFRqTnBOR0l4Tk9JQkJCb0NDQVVnQVRBQTABggEMCAQYAiAAKAAwADgAiAEBoAG_28Sj_sqYA6gBALIBAA%3D%3D"))
    }

    @Test fun leavesOtherKeysAlone() {
        assertEquals("0ofMyAMWGgAwAYIBDAgBGAAgACgBMAA4AKgBAQ%3D%3D",
            LiveChatApiParams.allMessages("0ofMyAMWGgAwAYIBDAgBGAAgACgBMAA4AKgBAQ%3D%3D"))
        assertEquals("not base64 !", LiveChatApiParams.allMessages("not base64 !"))
    }
}
