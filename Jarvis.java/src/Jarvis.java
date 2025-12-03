import javax.swing.*;
import javax.swing.text.DefaultCaret;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class Jarvis extends JFrame {

    // --- CONFIGURATION ---
    private static final String BOT_NAME = "JARVIS";
    private static final String USER_NAME = "Sir";
    
    // GUI Components
    private JTextArea chatArea;
    private JTextField inputField;
    private JLabel statusLabel;
    private boolean isSpeaking = false; // Prevents Jarvis from listening to himself

    public Jarvis() {
        // --- 1. SETUP GUI ---
        setTitle("JARVIS - AI Assistant");
        setSize(600, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // Styling (Iron Man Theme)
        Color bgDark = new Color(10, 10, 15);
        Color textCyan = new Color(0, 255, 255);
        Color textWhite = new Color(240, 240, 240);

        // Header
        JLabel title = new JLabel("J.A.R.V.I.S", SwingConstants.CENTER);
        title.setFont(new Font("Impact", Font.PLAIN, 40));
        title.setForeground(textCyan);
        title.setBackground(bgDark);
        title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // Chat Area
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setBackground(new Color(20, 20, 25));
        chatArea.setForeground(textWhite);
        chatArea.setFont(new Font("Consolas", Font.PLAIN, 16));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        
        // Auto-scroll to bottom
        DefaultCaret caret = (DefaultCaret)chatArea.getCaret();
        caret.setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
        
        JScrollPane scroll = new JScrollPane(chatArea);
        scroll.setBorder(null);
        add(scroll, BorderLayout.CENTER);

        // Input Panel (For Typing)
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 16));
        inputField.setBackground(new Color(40, 40, 45));
        inputField.setForeground(Color.WHITE);
        inputField.setCaretColor(Color.WHITE);
        
        JButton sendBtn = new JButton("SEND");
        sendBtn.setBackground(textCyan);
        sendBtn.setFont(new Font("Impact", Font.PLAIN, 16));

        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendBtn, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);

        // Status Bar
        statusLabel = new JLabel(" Initializing systems...");
        statusLabel.setForeground(Color.GREEN);
        statusLabel.setBackground(Color.BLACK);
        statusLabel.setOpaque(true);
        add(statusLabel, BorderLayout.SOUTH); // Replaces input panel visually? No, let's fix layout
        
        // Complex Layout fix: Put Input and Status at the bottom
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(statusLabel, BorderLayout.NORTH);
        bottomPanel.add(inputPanel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        // --- 2. EVENT LISTENERS (Typing) ---
        ActionListener sendAction = e -> {
            String text = inputField.getText();
            if (!text.trim().isEmpty()) {
                inputField.setText("");
                handleInput(text); // Process typed text
            }
        };
        inputField.addActionListener(sendAction);
        sendBtn.addActionListener(sendAction);

        // --- 3. START BACKGROUND THREADS ---
        // Start Voice Listener in a separate thread so GUI doesn't freeze
        new Thread(this::voiceListenerLoop).start();

        // Initial Greeting
        reply("System Online. I am listening via microphone and keyboard.");
    }

    // --- CORE BRAIN (Updated to fix the "noun?" error) ---
    private void handleInput(String input) {
        // Clean the input: remove special chars like ? or ! and trim spaces
        String cmd = input.toLowerCase().replaceAll("[?!.]", "").trim();
        log(USER_NAME, input);

        // 1. SYSTEM COMMANDS
        if (cmd.contains("notepad")) {
            reply("Opening Notepad.");
            runCmd("notepad");
        }
        else if (cmd.contains("chrome") || cmd.contains("browser")) {
            reply("Opening Browser.");
            openLink("https://www.google.com");
        }
        else if (cmd.contains("shutdown")) {
            reply("Shutting down system.");
            runCmd("shutdown -s -t 10");
        }
        else if (cmd.contains("time")) {
            reply("It is " + java.time.LocalTime.now().toString().substring(0, 5));
        }
        //2. SYSTEM COMMANDS (youtube)
        else if (cmd.contains("youtube")) {
            reply("Opening YouTube.");
            openLink("https://www.youtube.com");
        }
        // Playing something on Youtube
        else if (cmd.startsWith("play")) {
            String song = cmd.replace("play", "").trim();
            reply("Playing " + song + " on YouTube.");
            openLink("https://www.youtube.com/results?search_query=" + song.replace(" ", "+"));
        }
        // 2. CONVERSATION
        else if (cmd.equals("hello") || cmd.equals("hi")) {
            reply("Hello, Sir. Ready for your commands.");
        }
        // 3. INTELLIGENCE
        else if (cmd.startsWith("what is") || cmd.startsWith("who is") || cmd.startsWith("tell me about")) {
            // Remove the command words
            String term = cmd.replaceAll("^(what is|who is|tell me about)\\s+", "").trim();

            // Extra cleaning for the search term
            term = term.replaceAll("[^a-zA-Z0-9 ]", "");

            reply("Searching my database for " + term + "...");

            String finalTerm = term; // specific variable for thread usage
            new Thread(() -> {
                String result = fetchWikipediaSummary(finalTerm);
                reply(result);
            }).start();
        }
        // 4. FALLBACK
        else {
            reply("I am not sure how to do that yet, Sir.");
        }
    }

    // --- OUTPUT METHODS ---
    private void reply(String text) {
        log(BOT_NAME, text); // Write to screen
        speak(text);         // Speak aloud
    }

    private void log(String user, String text) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(user + ": " + text + "\n\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    // --- VOICE INPUT BRIDGE (PowerShell) ---
    private void voiceListenerLoop() {
        // Give the system time to start
        try { Thread.sleep(1000); } catch (Exception e) {}

        while (true) {
            if (!isSpeaking) {
                SwingUtilities.invokeLater(() -> statusLabel.setText(" [LISTENING VIA MIC]"));
                String heard = listenWithPowerShell();
                
                if (heard != null && !heard.equals("none") && !heard.isEmpty()) {
                    SwingUtilities.invokeLater(() -> statusLabel.setText(" [PROCESSING]"));
                    handleInput(heard);
                }
            } else {
                SwingUtilities.invokeLater(() -> statusLabel.setText(" [SPEAKING...]"));
                try { Thread.sleep(500); } catch (Exception e) {}
            }
        }
    }

    private String listenWithPowerShell() {
        try {
            // PowerShell script to record 3 seconds of audio and recognize it
            String psCommand = 
                "Add-Type -AssemblyName System.Speech; " +
                "$rec = New-Object System.Speech.Recognition.SpeechRecognitionEngine; " +
                "$rec.SetInputToDefaultAudioDevice(); " +
                "$rec.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar)); " +
                "$rec.InitialSilenceTimeout = [TimeSpan]::FromSeconds(0.5); " +
                "$rec.BabbleTimeout = [TimeSpan]::FromSeconds(0.5); " +
                "$result = $rec.Recognize([TimeSpan]::FromSeconds(4)); " + // Listen for up to 4 seconds
                "if($result) { Write-Output $result.Text } else { Write-Output 'none' }";

            ProcessBuilder pb = new ProcessBuilder("powershell", "-Command", psCommand);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = reader.readLine();
            p.waitFor();
            return line;
        } catch (Exception e) {
            return "none";
        }
    }

    // --- VOICE OUTPUT BRIDGE (PowerShell) ---
    private void speak(String text) {
        isSpeaking = true; // Pause listening
        new Thread(() -> {
            try {
                // Escape special characters for PowerShell
                String safeText = text.replace("\"", "").replace("'", "");
                
                String psCommand = 
                    "Add-Type -AssemblyName System.Speech; " +
                    "$syn = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                    "$syn.SelectVoiceByHints('Male'); " + // Tries to pick a Male voice (Jarvis style)
                    "$syn.Speak('" + safeText + "');";

                ProcessBuilder pb = new ProcessBuilder("powershell", "-Command", psCommand);
                pb.start().waitFor();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                isSpeaking = false; // Resume listening
            }
        }).start();
    }

    // --- INTELLIGENCE (Wikipedia API Wrapper) ---
    // This makes it "Smart" without needing external libraries
    private String fetchWikipediaSummary(String term) {
        try {
            // Encode the term (e.g., "Iron Man" -> "Iron%20Man")
            String encodedTerm = URLEncoder.encode(term, StandardCharsets.UTF_8.toString());
            String urlString = "https://en.wikipedia.org/api/rest_v1/page/summary/" + encodedTerm;
            
            URL url = new URL(urlString);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "JarvisBot/1.0"); // Wikipedia requires a User-Agent

            if (conn.getResponseCode() != 200) {
                return "I could not find information on " + term + " in my database.";
            }

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            String inputLine;
            StringBuilder content = new StringBuilder();
            while ((inputLine = in.readLine()) != null) {
                content.append(inputLine);
            }
            in.close();

            // MANUAL JSON PARSING (Because no external libraries allowed)
            // We look for the "extract":" key and read the text after it.
            String json = content.toString();
            String key = "\"extract\":\"";
            int startIndex = json.indexOf(key);
            
            if (startIndex != -1) {
                startIndex += key.length();
                int endIndex = json.indexOf("\",", startIndex);
                if (endIndex != -1) {
                    return json.substring(startIndex, endIndex);
                }
            }
            return "I found the record, but couldn't read the summary.";

        } catch (Exception e) {
            return "I am unable to connect to the internet right now.";
        }
    }

    // --- SYSTEM UTILS ---
    private void runCmd(String cmd) {
        try { Runtime.getRuntime().exec(cmd); } catch (Exception e) { e.printStackTrace(); }
    }
    
    private void openLink(String url) {
        try { Desktop.getDesktop().browse(new URI(url)); } catch (Exception e) {}
    }

    // --- MAIN ---
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Jarvis().setVisible(true));
    }
}