package com.mycompany.p;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;
import java.util.Scanner;

public class P {

    private String storedFirstName;
    private String storedLastName;
    private String storedUsername;
    private String storedPassword;
    private String storedCellPhone;

    public static int totalMessagesSent = 0;
    public static String senderName = "";

    public static ArrayList<String> sentMessagesArray = new ArrayList<>();
    public static ArrayList<String> storedMessagesArray = new ArrayList<>();
    public static ArrayList<String> disregardedMessages = new ArrayList<>();
    public static ArrayList<String> messageHashArray = new ArrayList<>();
    public static ArrayList<String> messageIDArray = new ArrayList<>();

    private static final Scanner scanner = new Scanner(System.in);

    public boolean checkUserName(String username) {
        return username.contains("_") && username.length() <= 5;
    }

    public boolean checkPasswordComplexity(String password) {
        return password.matches("^(?=.*[A-Z])(?=.*[0-9])(?=.*[^a-zA-Z0-9]).{8,}$");
    }

    public boolean checkCellPhoneNumber(String cellPhone) {
        return cellPhone.matches("\\+27[1-9][0-9]{8}") || cellPhone.matches("0[0-9]{9}");
    }

    public String registerUser(String firstName, String lastName, String username,
                               String password, String cellPhone) {
        if (!checkUserName(username)) {
            return "Username is not correctly formatted; please ensure that your username contains an underscore and is no more than five characters in length.";
        }
        if (!checkPasswordComplexity(password)) {
            return "Password is not correctly formatted; please ensure that the password contains at least eight characters, a capital letter, a number, and a special character.";
        }
        if (!checkCellPhoneNumber(cellPhone)) {
            return "Cell phone number incorrectly formatted or does not contain international code.";
        }

        storedFirstName = firstName;
        storedLastName = lastName;
        storedUsername = username;
        storedPassword = password;
        storedCellPhone = cellPhone;

        return "User registered successfully!";
    }

    public boolean loginUser(String username, String password) {
        if (storedUsername == null) return false;
        return storedUsername.equals(username) && storedPassword.equals(password);
    }

    public String returnLoginStatus(String username, String password) {
        if (loginUser(username, password)) {
            senderName = storedFirstName + " " + storedLastName;
            return "Welcome " + storedFirstName + ", " + storedLastName + " it is great to see you.";
        } else {
            return "Username or password incorrect, please try again.";
        }
    }

    public static class Message {
        String messageID;
        private int messageNumber;
        private String recipient;
        private String messageText;
        private String messageHash;

        public Message(int messageNumber) {
            this.messageID = generateMessageID();
            this.messageNumber = messageNumber;
        }

        private String generateMessageID() {
            Random rand = new Random();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 10; i++) {
                sb.append(rand.nextInt(10));
            }
            return sb.toString();
        }

        // ---- Missing setters ----
        public void setRecipient(String recipient) {
            this.recipient = recipient;
        }

        public void setMessageText(String messageText) {
            this.messageText = messageText;
        }
        // -------------------------

        public boolean checkMessageID() {
            return this.messageID != null && this.messageID.length() <= 10;
        }

        public String checkRecipientCell(String cell) {
            if ((cell.length() <= 12 && cell.startsWith("+")) || (cell.length() == 10 && cell.startsWith("0"))) {
                return "Cell number accepted.";
            }
            return "Invalid cell format. Must be max 10-12 chars and start with a code.";
        }

        public String createMessageHash() {
            // Guard against null/empty messageText
            if (messageText == null || messageText.trim().isEmpty()) {
                this.messageHash = "INVALID_HASH";
                return this.messageHash;
            }
            String firstTwoID = this.messageID.substring(0, 2);
            String trimmed = this.messageText.trim();
            String[] words = trimmed.split("\\s+");

            String firstWord = words[0];
            String lastWord = words[words.length - 1];

            firstWord = firstWord.replaceAll("[^a-zA-Z0-9]", "");
            lastWord = lastWord.replaceAll("[^a-zA-Z0-9]", "");

            this.messageHash = (firstTwoID + ":" + this.messageNumber + ":" + firstWord + lastWord).toUpperCase();
            return this.messageHash;
        }

        public String sentMessage() {
            System.out.println("\nWhat would you like to do?");
            System.out.println("1) Send Message");
            System.out.println("2) Discard Message");
            System.out.println("3) Store Message to send later");
            System.out.print("Your choice: ");
            String choice = scanner.nextLine();

            messageIDArray.add(messageID);
            messageHashArray.add(messageHash);

            String recordsTemplate = messageID + "\t" + messageHash + "\t" + recipient + "\t" + messageText + "\t" + senderName;

            switch (choice) {
                case "1":
                    P.totalMessagesSent++;
                    P.sentMessagesArray.add(recordsTemplate);
                    return "Message successfully sent.";

                case "2":
                    P.disregardedMessages.add(recordsTemplate);
                    return "Message discarded.";

                case "3":
                    storeMessage(messageID, messageHash, recipient, messageText);
                    return "Message successfully stored.";

                default:
                    P.disregardedMessages.add(recordsTemplate);
                    return "Invalid choice. Message discarded.";
            }
        }

        public void storeMessage(String id, String hash, String recip, String text) {
            try (FileWriter fw = new FileWriter("stored_messages.json", true)) {
                fw.write("{\n");
                fw.write("  \"messageID\": \"" + id + "\",\n");
                fw.write("  \"hash\": \"" + hash + "\",\n");
                fw.write("  \"recipient\": \"" + recip + "\",\n");
                fw.write("  \"message\": \"" + text + "\",\n");
                fw.write("  \"sender\": \"" + senderName + "\"\n");
                fw.write("},\n");
            } catch (IOException e) {
                System.out.println("Could not save to file: " + e.getMessage());
            }
        }

        public static void loadStoredMessagesFromFile() {
            storedMessagesArray.clear();

            File file = new File("stored_messages.json");
            if (!file.exists()) return;

            try (BufferedReader br = new BufferedReader(new FileReader(file))) {
                String line;
                String id = "", hash = "", recip = "", msg = "", sender = "";
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith("\"messageID\"")) id = jsonValue(line);
                    else if (line.startsWith("\"hash\"")) hash = jsonValue(line);
                    else if (line.startsWith("\"recipient\"")) recip = jsonValue(line);
                    else if (line.startsWith("\"message\"")) msg = jsonValue(line);
                    else if (line.startsWith("\"sender\"")) sender = jsonValue(line);
                    else if (line.equals("},") || line.equals("}")) {
                        if (!id.isEmpty()) {
                            storedMessagesArray.add(id + "\t" + hash + "\t" + recip + "\t" + msg + "\t" + sender);
                            if (!messageHashArray.contains(hash)) messageHashArray.add(hash);
                            if (!messageIDArray.contains(id)) messageIDArray.add(id);
                            id = hash = recip = msg = sender = "";
                        }
                    }
                }
            } catch (IOException e) {
                System.out.println("Could not read stored messages file: " + e.getMessage());
            }
        }

        private static String jsonValue(String line) {
            int colon = line.indexOf(':');
            if (colon < 0) return "";
            String v = line.substring(colon + 1).trim();
            if (v.endsWith(",")) v = v.substring(0, v.length() - 1).trim();
            if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
                v = v.substring(1, v.length() - 1);
            }
            return v;
        }

        public static void displaySenderRecipientStored() {
            if (storedMessagesArray.isEmpty()) {
                System.out.println("No stored messages found.");
                return;
            }
            System.out.println("\n===== STORED MESSAGES - SENDERS & RECIPIENTS =====");
            for (int i = 0; i < storedMessagesArray.size(); i++) {
                String[] p = storedMessagesArray.get(i).split("\t", -1);
                String send = p.length > 4 ? p[4] : senderName;
                System.out.println("Sender: " + send + " | Recipient: " + p[2]);
            }
        }

        public static void displayLongestStoredMessage() {
            if (storedMessagesArray.isEmpty()) {
                System.out.println("No stored messages found.");
                return;
            }
            int longestIndex = 0;
            int maxLength = 0;
            for (int i = 0; i < storedMessagesArray.size(); i++) {
                String[] parts = storedMessagesArray.get(i).split("\t", -1);
                if (parts.length >= 4) {
                    String msgText = parts[3];
                    if (msgText.length() > maxLength) {
                        maxLength = msgText.length();
                        longestIndex = i;
                    }
                }
            }
            String[] longestParts = storedMessagesArray.get(longestIndex).split("\t", -1);
            System.out.println("\n===== LONGEST STORED MESSAGE =====");
            System.out.println("Sender: " + (longestParts.length > 4 ? longestParts[4] : senderName));
            System.out.println("Recipient: " + longestParts[2]);
            System.out.println("Message: " + longestParts[3]);
            System.out.println("Message ID: " + longestParts[0]);
        }
    }

    // ========== MAIN METHOD ==========
    public static void main(String[] args) {
        P app = new P();
        System.out.println("===== QUICK CHAT APP =====");

        // Registration
        System.out.print("Enter first name: ");
        String firstName = scanner.nextLine();
        System.out.print("Enter last name: ");
        String lastName = scanner.nextLine();
        System.out.print("Enter username (max 5 chars, must contain '_'): ");
        String username = scanner.nextLine();
        System.out.print("Enter password (>=8 chars, one uppercase, one digit, one special): ");
        String password = scanner.nextLine();
        System.out.print("Enter cell phone number (SA format: +27XXXXXXXXX or 0XXXXXXXXX): ");
        String cell = scanner.nextLine();

        String regResult = app.registerUser(firstName, lastName, username, password, cell);
        System.out.println(regResult);
        if (!regResult.equals("User registered successfully!")) {
            return;
        }

        // Login
        System.out.print("\nLogin - Username: ");
        String loginUser = scanner.nextLine();
        System.out.print("Password: ");
        String loginPass = scanner.nextLine();
        System.out.println(app.returnLoginStatus(loginUser, loginPass));
        if (!app.loginUser(loginUser, loginPass)) {
            return;
        }

        // Load previously stored messages
        Message.loadStoredMessagesFromFile();

        // Compose a message
        System.out.print("\nEnter recipient's cell number: ");
        String recipientCell = scanner.nextLine();
        System.out.print("Enter your message text: ");
        String messageText = scanner.nextLine();

        Message msg = new Message(P.totalMessagesSent + 1);
        msg.setRecipient(recipientCell);
        msg.setMessageText(messageText);
        msg.createMessageHash();

        String actionResult = msg.sentMessage();
        System.out.println(actionResult);

        // Display statistics
        System.out.println("\n===== STATISTICS =====");
        System.out.println("Total messages sent: " + P.totalMessagesSent);
        System.out.println("Stored messages count: " + P.storedMessagesArray.size());
        Message.displaySenderRecipientStored();
        Message.displayLongestStoredMessage();

        scanner.close();
    }
}