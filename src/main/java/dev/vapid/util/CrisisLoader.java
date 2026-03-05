package dev.vapid.util; 

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CrisisLoader {
    
    private static final List<String> crises = new ArrayList<>();
    private static final Random random = new Random();
    private static boolean loaded = false;

    private static void load() {
        try (InputStream is = CrisisLoader.class.getClassLoader().getResourceAsStream("minor_inconveniences.txt")) {
            if (is != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.trim().isEmpty()) {
                            crises.add(line.trim());
                        }
                    }
                }
                System.out.println("[CONFIG] Successfully loaded " + crises.size() + " minor inconveniences.");
            } else {
                System.out.println("[CONFIG ERROR] Could not find minor_inconveniences.txt!");
                crises.add("My external file of complaints failed to load, which is honestly a tragedy.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getRandomCrisis() {
        if (crises.isEmpty()) {
        	if (!loaded) {
        		load();
        		loaded = true;
        	} 
        }
        if (crises.isEmpty()) {
        	return "The universe is fundamentally flawed today.";
        }
        return crises.get(random.nextInt(crises.size()));
    }
}