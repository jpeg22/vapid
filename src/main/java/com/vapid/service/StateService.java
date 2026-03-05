package com.vapid.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class StateService {

    // Store the memory in the server's temp directory so it survives Tomcat redeploys
    private static final Path STATE_FILE = Paths.get(System.getProperty("java.io.tmpdir"), "vapid_last_proposal.txt");

    public void saveProposal(String proposal) {
        try {
            Files.writeString(STATE_FILE, proposal);
            System.out.println("[STATE] Saved proposal to disk: " + STATE_FILE.toAbsolutePath());
        } catch (Exception e) {
            System.err.println("[STATE ERROR] Could not save memory.");
        }
    }

    public String getLastProposal() {
        try {
            if (Files.exists(STATE_FILE)) {
                return Files.readString(STATE_FILE);
            }
        } catch (Exception e) {
            System.err.println("[STATE ERROR] Could not read memory.");
        }
        return null;
    }

    public void clearMemory() {
        try {
            Files.deleteIfExists(STATE_FILE);
            System.out.println("[STATE] Memory wiped clean.");
        } catch (Exception e) {
            System.err.println("[STATE ERROR] Could not clear memory.");
        }
    }
}