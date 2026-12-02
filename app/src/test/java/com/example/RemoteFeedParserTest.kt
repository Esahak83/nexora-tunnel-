package com.example

import com.example.data.ConfigSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RemoteFeedParserTest {

  @Test
  fun parseRemoteFeedDeduplicatesDuplicateIdsAndNormalizesCategory() {
    val rawDupJson = """
      {
        "configs": [
          {"id": "dup-id", "name": "S1", "category": "MY_CONFIGS", "host": "h1", "port": 22, "sshUsername": "u1"},
          {"id": "dup-id", "name": "S2", "host": "h2", "port": 22, "sshUsername": "u2"}
        ]
      }
    """.trimIndent()
    val parsed = ConfigSerializer.parseRemoteFeed(rawDupJson)
    assertEquals(2, parsed.configs.size)
    assertNotEquals(parsed.configs[0].id, parsed.configs[1].id)
    assertEquals("TUNNELS", parsed.configs[0].category)
    assertEquals("TUNNELS", parsed.configs[1].category)
  }
}
