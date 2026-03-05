package com.vapid.scheduler;

import com.vapid.config.ConfigLoader;
import com.vapid.service.EmailService;
import com.vapid.service.GeminiService;
import com.vapid.service.StateService;

import org.quartz.*;
import java.util.List;

public class VapidInboxJob implements Job {

    private final EmailService emailService = new EmailService();
    private final GeminiService geminiService = new GeminiService();
    private final StateService stateService = new StateService();
    
    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        System.out.println("[INBOX AGENT] Checking for approvals...");

        try {
        	List<String> userReplies = emailService.checkInboxAndGetTexts();

        	for (String reply : userReplies) {
        	    if (reply.trim().equalsIgnoreCase("YES") || EmailService.isApproval(reply)) { 
        	        System.out.println("[VAPID] User said YES. Initiating document dump.");

        	        // Pull directly from the hard drive
        	        String lastProposal = stateService.getLastProposal();

        	        if (lastProposal != null && !lastProposal.isEmpty()) {
        	            String artifact = geminiService.generateApprovedArtifact(lastProposal);
        	            
        	            emailService.sendArtifact(
        	                ConfigLoader.get("admin.email"), 
        	                "TECHNICAL ARTIFACT: " + new java.util.Date(), 
        	                artifact
        	            );
        	            
        	            // Wipe the file so we don't repeat the artifact
        	            stateService.clearMemory();
        	            System.out.println("[VAPID] Artifact delivered. Memory cleared.");
        	        } else {
        	            System.out.println("[VAPID] User said YES, but my hard drive memory is blank.");
        	        }
        	    } else {
        	        // --- OPEN CHAT MODE ---
        	        System.out.println("[VAPID] Email received, but it wasn't an approval. Routing to Open Chat.");
        	        
        	        // Extract just what the user typed to avoid sending quoted email history to Gemini
        	        String cleanText = emailService.extractCleanReply(reply);
        	        
        	        if (cleanText != null && !cleanText.isEmpty()) {
        	            System.out.println("[VAPID] User said: " + cleanText);
        	            
        	            // Ask Gemini to reply in character
        	            String chatResponse = geminiService.generateChatReply(cleanText);
        	            
        	            // Email the sassy response back
        	            emailService.sendArtifact(
        	                ConfigLoader.get("admin.email"), 
        	                "RE: Vibe Check", 
        	                chatResponse
        	            );
        	            System.out.println("[VAPID] Conversational reply sent.");
        	        } else {
        	            System.out.println("[VAPID] Extracted text was empty. Ignoring.");
        	        }
        	    }
        	}
        } catch (Exception e) {
            System.err.println("[INBOX AGENT] Failed to process inbox.");
            e.printStackTrace();
        }
    }
}