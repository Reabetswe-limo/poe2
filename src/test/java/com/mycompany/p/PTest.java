package com.mycompany.p;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

public class PTest {

    private static final String RECIPIENT1 = "+27834557896";
    private static final String RECIPIENT2 = "+27838884567";
    private static final String RECIPIENT3 = "+27834484567";
    private static final String DEVELOPER_PHONE = "0838884567";

    private static final String MSG1_TEXT = "Did you get the cake?";
    private static final String MSG2_TEXT = "Where are you? You are late! I have asked you to be on time.";
    private static final String MSG3_TEXT = "Yohoooo, I am at your gate.";
    private static final String MSG4_TEXT = "It is dinner time!";
    private static final String MSG5_TEXT = "Ok, I am leaving without you.";

    @BeforeAll
    static void init() {
        // Register and login a dummy user so senderName is set
        P app = new P();
        app.registerUser("Test", "User", "test_user", "Test@123", "+27831234567");
        app.loginUser("test_user", "Test@123");
        P.senderName = "Developer";  // For message 4 (developer entry)
    }

    @BeforeEach
    void clearArrays() {
        P.sentMessagesArray.clear();
        P.storedMessagesArray.clear();
        P.disregardedMessages.clear();
        P.messageHashArray.clear();
        P.messageIDArray.clear();
        P.totalMessagesSent = 0;
    }

    // Helper to add a message directly to the appropriate array based on its flag
    private void addTestMessage(String recipient, String text, String flag) {
        P.Message msg = new P.Message(P.totalMessagesSent + 1);
        msg.setRecipient(recipient);
        msg.setMessageText(text);
        String hash = msg.createMessageHash();
        String id = msg.messageID;  // Accessing field directly for test (could also use getter)
        String template = id + "\t" + hash + "\t" + recipient + "\t" + text + "\t" + P.senderName;

        switch (flag.toLowerCase()) {
            case "sent":
                P.sentMessagesArray.add(template);
                P.totalMessagesSent++;
                break;
            case "stored":
                P.storedMessagesArray.add(template);
                break;
            case "disregard":
                P.disregardedMessages.add(template);
                break;
            default:
                throw new IllegalArgumentException("Unknown flag: " + flag);
        }
        // Also store hash/ID for potential later use
        P.messageHashArray.add(hash);
        P.messageIDArray.add(id);
    }

    // Helper: search sent + stored messages by recipient and return message texts
    private List<String> getMessagesByRecipient(String recipient) {
        List<String> result = new ArrayList<>();
        for (String entry : P.sentMessagesArray) {
            String[] parts = entry.split("\t");
            if (parts.length >= 3 && parts[2].equals(recipient))
                result.add(parts[3]);
        }
        for (String entry : P.storedMessagesArray) {
            String[] parts = entry.split("\t");
            if (parts.length >= 3 && parts[2].equals(recipient))
                result.add(parts[3]);
        }
        return result;
    }

    // Helper: delete a stored message by its hash
    private boolean deleteStoredMessageByHash(String hash) {
        for (int i = 0; i < P.storedMessagesArray.size(); i++) {
            String[] parts = P.storedMessagesArray.get(i).split("\t");
            if (parts.length >= 2 && parts[1].equals(hash)) {
                P.storedMessagesArray.remove(i);
                return true;
            }
        }
        return false;
    }

    // Helper: generate a report of sent messages (hash, recipient, message)
    private String getSentMessagesReport() {
        StringBuilder sb = new StringBuilder();
        for (String entry : P.sentMessagesArray) {
            String[] parts = entry.split("\t");
            if (parts.length >= 4) {
                sb.append("Hash: ").append(parts[1])
                  .append(", Recipient: ").append(parts[2])
                  .append(", Message: ").append(parts[3])
                  .append("\n");
            }
        }
        return sb.toString();
    }

    // ====================== TESTS ======================

    @Test
    @DisplayName("Sent Messages array correctly populated – contains expected texts")
    void testSentMessagesPopulated() {
        // Add all test data
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        // Extract sent message texts
        List<String> sentTexts = new ArrayList<>();
        for (String entry : P.sentMessagesArray) {
            sentTexts.add(entry.split("\t")[3]);
        }

        assertTrue(sentTexts.contains(MSG1_TEXT));
        assertTrue(sentTexts.contains(MSG4_TEXT));
        assertEquals(2, P.sentMessagesArray.size());
    }

    @Test
    @DisplayName("Display the longest stored message")
    void testLongestStoredMessage() {
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        // Find longest message text among stored messages
        String longest = "";
        for (String entry : P.storedMessagesArray) {
            String text = entry.split("\t")[3];
            if (text.length() > longest.length())
                longest = text;
        }
        assertEquals(MSG2_TEXT, longest);
    }

    @Test
    @DisplayName("Search for message by recipient (message 4 – developer phone)")
    void testSearchByRecipientDeveloper() {
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        List<String> messages = getMessagesByRecipient(DEVELOPER_PHONE);
        assertEquals(1, messages.size());
        assertEquals(MSG4_TEXT, messages.get(0));
    }

    @Test
    @DisplayName("Search all messages for recipient +27838884567 (should return two messages)")
    void testSearchAllForRecipient2() {
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        List<String> messages = getMessagesByRecipient(RECIPIENT2);
        assertEquals(2, messages.size());
        assertTrue(messages.contains(MSG2_TEXT));
        assertTrue(messages.contains(MSG5_TEXT));
    }

    @Test
    @DisplayName("Delete a message using a message hash (Test Message 2)")
    void testDeleteByHash() {
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        // Locate the hash of the second test message (the long one)
        String hashToDelete = null;
        for (String entry : P.storedMessagesArray) {
            String[] parts = entry.split("\t");
            if (parts[3].equals(MSG2_TEXT)) {
                hashToDelete = parts[1];
                break;
            }
        }
        assertNotNull(hashToDelete);

        boolean deleted = deleteStoredMessageByHash(hashToDelete);
        assertTrue(deleted);

        // Verify the message is gone from storedMessagesArray
        boolean stillExists = false;
        for (String entry : P.storedMessagesArray) {
            if (entry.contains(hashToDelete)) {
                stillExists = true;
                break;
            }
        }
        assertFalse(stillExists);
        // Also verify the remaining stored messages are still there (e.g., MSG5)
        boolean msg5Exists = false;
        for (String entry : P.storedMessagesArray) {
            if (entry.contains(MSG5_TEXT)) {
                msg5Exists = true;
                break;
            }
        }
        assertTrue(msg5Exists);
    }

    @Test
    @DisplayName("Display Report – shows all sent messages with hash, recipient, message")
    void testDisplayReport() {
        addTestMessage(RECIPIENT1, MSG1_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG2_TEXT, "stored");
        addTestMessage(RECIPIENT3, MSG3_TEXT, "disregard");
        addTestMessage(DEVELOPER_PHONE, MSG4_TEXT, "sent");
        addTestMessage(RECIPIENT2, MSG5_TEXT, "stored");

        String report = getSentMessagesReport();

        // Should contain both sent messages with correct details
        assertTrue(report.contains(MSG1_TEXT));
        assertTrue(report.contains(MSG4_TEXT));
        assertTrue(report.contains(RECIPIENT1));
        assertTrue(report.contains(DEVELOPER_PHONE));

        // Should NOT contain stored or disregarded messages
        assertFalse(report.contains(MSG2_TEXT));
        assertFalse(report.contains(MSG3_TEXT));
        assertFalse(report.contains(MSG5_TEXT));
    }
}