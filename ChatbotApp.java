import javax.swing.*;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

public class ChatbotApp extends JFrame {

    // Theme Color Palette (Catppuccin Mocha inspired)
    private static final Color COLOR_BG = new Color(0x1E, 0x1E, 0x2E);          // Deep dark base
    private static final Color COLOR_SIDE_BG = new Color(0x18, 0x18, 0x25);     // Darker sidebar bg
    private static final Color COLOR_CARD_BG = new Color(0x25, 0x25, 0x38);     // Light container bg
    private static final Color COLOR_INPUT_BG = new Color(0x11, 0x11, 0x1B);    // Pitch dark input field
    private static final Color COLOR_TEXT_PRIMARY = new Color(0xCD, 0xD6, 0xF4);  // White/lavender text
    private static final Color COLOR_TEXT_MUTED = new Color(0xA6, 0xAD, 0xC8);   // Muted gray text
    private static final Color COLOR_ACCENT_BLUE = new Color(0x89, 0xB4, 0xFA);  // Primary Blue (User bubble)
    private static final Color COLOR_ACCENT_GREEN = new Color(0xA6, 0xE3, 0xA1); // Mint Green (System/Success)
    private static final Color COLOR_ACCENT_PURPLE = new Color(0xCBA6F7);       // Lavender/Purple
    private static final Color COLOR_ACCENT_RED = new Color(0xF3, 0x8B, 0xA8);    // Coral/Red
    private static final Color COLOR_ACCENT_YELLOW = new Color(0xF9, 0xE2, 0xAF); // Muted Yellow

    // Typography
    private static final Font FONT_HEADER = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    // File path for saving custom training data
    private static final String KNOWLEDGE_FILE = "chatbot_knowledge.txt";

    // Chatbot Engine & Knowledge Base
    private final ChatbotEngine chatbotEngine = new ChatbotEngine();
    private final KnowledgeBase knowledgeBase = new KnowledgeBase();

    // UI Components
    private JPanel chatHistoryPanel;
    private JScrollPane chatScrollPane;
    private ModernTextField txtInputMessage;
    private ModernTextField txtTrainQuestion;
    private JTextArea txtTrainAnswer;
    private JPanel listFaqPanel;
    private JLabel lblFaqCount;

    public ChatbotApp() {
        super("AI Interactive Chatbot");
        initComponents();
        setupLayout();
        loadAndTrain();
        
        // Initial bot greeting
        addBotMessage("Hello! I am Aegis, your AI Assistant. How can I help you today?\n" +
                "Tip: You can ask standard questions, ask for a joke, check the time, or train me with new questions in the left panel!");
    }

    private void initComponents() {
        chatHistoryPanel = new JPanel();
        chatHistoryPanel.setLayout(new BoxLayout(chatHistoryPanel, BoxLayout.Y_AXIS));
        chatHistoryPanel.setBackground(COLOR_BG);
        chatHistoryPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        chatScrollPane = new JScrollPane(chatHistoryPanel);
        chatScrollPane.setBorder(BorderFactory.createEmptyBorder());
        chatScrollPane.setOpaque(false);
        chatScrollPane.getViewport().setOpaque(false);
        chatScrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        chatScrollPane.getVerticalScrollBar().setBackground(COLOR_BG);
        chatScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        txtInputMessage = new ModernTextField("Type your message here...");
        // Add Enter key trigger to input field
        txtInputMessage.addActionListener(e -> sendMessage());

        txtTrainQuestion = new ModernTextField("e.g., What is your favorite hobby?");
        
        txtTrainAnswer = new JTextArea();
        txtTrainAnswer.setFont(FONT_BODY);
        txtTrainAnswer.setForeground(COLOR_TEXT_PRIMARY);
        txtTrainAnswer.setBackground(COLOR_INPUT_BG);
        txtTrainAnswer.setCaretColor(COLOR_TEXT_PRIMARY);
        txtTrainAnswer.setLineWrap(true);
        txtTrainAnswer.setWrapStyleWord(true);
        txtTrainAnswer.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(10, new Color(0x31, 0x32, 0x44)),
                new EmptyBorder(8, 10, 8, 10)
        ));

        listFaqPanel = new JPanel();
        listFaqPanel.setLayout(new BoxLayout(listFaqPanel, BoxLayout.Y_AXIS));
        listFaqPanel.setBackground(COLOR_SIDE_BG);

        lblFaqCount = new JLabel("Trained FAQs: 0");
        lblFaqCount.setFont(FONT_SUBTITLE);
        lblFaqCount.setForeground(COLOR_TEXT_MUTED);
    }

    private void setupLayout() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 700);
        setMinimumSize(new Dimension(850, 600));
        setLocationRelativeTo(null);

        JPanel mainPane = new JPanel(new BorderLayout(0, 0));
        setContentPane(mainPane);

        // 1. LEFT SIDEBAR PANEL (Training & Knowledge Base Manager)
        JPanel sidebarPanel = new JPanel(new BorderLayout());
        sidebarPanel.setBackground(COLOR_SIDE_BG);
        sidebarPanel.setPreferredSize(new Dimension(340, 0));
        sidebarPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0x31, 0x32, 0x44)));

        // Sidebar Header
        JPanel sidebarHeader = new JPanel(new BorderLayout());
        sidebarHeader.setOpaque(false);
        sidebarHeader.setBorder(new EmptyBorder(20, 20, 10, 20));
        JLabel lblSidebarTitle = new JLabel("BOT TRAINING CENTER");
        lblSidebarTitle.setFont(FONT_HEADER);
        lblSidebarTitle.setForeground(COLOR_ACCENT_PURPLE);
        sidebarHeader.add(lblSidebarTitle, BorderLayout.WEST);
        sidebarHeader.add(lblFaqCount, BorderLayout.SOUTH);
        sidebarPanel.add(sidebarHeader, BorderLayout.NORTH);

        // Sidebar Center (Inputs and FAQ list)
        JPanel sidebarCenter = new JPanel(new GridBagLayout());
        sidebarCenter.setOpaque(false);
        sidebarCenter.setBorder(new EmptyBorder(10, 20, 20, 20));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.gridx = 0;
        gbc.weightx = 1.0;

        JLabel lblQuestion = new JLabel("TRAINING QUESTION");
        lblQuestion.setFont(FONT_SUBTITLE);
        lblQuestion.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 0;
        sidebarCenter.add(lblQuestion, gbc);

        gbc.gridy = 1;
        sidebarCenter.add(txtTrainQuestion, gbc);

        JLabel lblAnswer = new JLabel("TRAINING RESPONSE");
        lblAnswer.setFont(FONT_SUBTITLE);
        lblAnswer.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 2;
        sidebarCenter.add(lblAnswer, gbc);

        gbc.gridy = 3;
        gbc.weighty = 0.15; // Give text area some vertical space
        gbc.fill = GridBagConstraints.BOTH;
        sidebarCenter.add(new JScrollPane(txtTrainAnswer) {{
            setBorder(BorderFactory.createEmptyBorder());
            setOpaque(false);
            getViewport().setOpaque(false);
        }}, gbc);
        gbc.weighty = 0.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        ModernButton btnTrain = new ModernButton("Train Chatbot", COLOR_ACCENT_PURPLE);
        btnTrain.addActionListener(e -> trainBotAction());
        gbc.gridy = 4;
        sidebarCenter.add(btnTrain, gbc);

        JSeparator sidebarSeparator = new JSeparator();
        sidebarSeparator.setForeground(new Color(0x31, 0x32, 0x44));
        gbc.gridy = 5;
        sidebarCenter.add(sidebarSeparator, gbc);

        JLabel lblBrain = new JLabel("KNOWLEDGE BASE CORPUS");
        lblBrain.setFont(FONT_SUBTITLE);
        lblBrain.setForeground(COLOR_TEXT_MUTED);
        gbc.gridy = 6;
        sidebarCenter.add(lblBrain, gbc);

        // Scrollable list of trained FAQs
        JScrollPane faqListScroll = new JScrollPane(listFaqPanel);
        faqListScroll.setBorder(BorderFactory.createEmptyBorder());
        faqListScroll.setOpaque(false);
        faqListScroll.getViewport().setOpaque(false);
        faqListScroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        faqListScroll.getVerticalScrollBar().setUnitIncrement(16);

        gbc.gridy = 7;
        gbc.weighty = 0.85; // Fill remaining space with the corpus list
        gbc.fill = GridBagConstraints.BOTH;
        sidebarCenter.add(faqListScroll, gbc);

        sidebarPanel.add(sidebarCenter, BorderLayout.CENTER);
        mainPane.add(sidebarPanel, BorderLayout.WEST);

        // 2. RIGHT CHAT PANEL
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBackground(COLOR_BG);

        // Chat Header
        JPanel chatHeader = new JPanel(new BorderLayout());
        chatHeader.setBackground(COLOR_CARD_BG);
        chatHeader.setBorder(new EmptyBorder(15, 25, 15, 25));
        
        JPanel headerInfo = new JPanel(new GridLayout(2, 1, 0, 2));
        headerInfo.setOpaque(false);
        JLabel lblBotName = new JLabel("AEGIS CHATBOT");
        lblBotName.setFont(FONT_HEADER);
        lblBotName.setForeground(COLOR_TEXT_PRIMARY);
        
        JLabel lblBotStatus = new JLabel("● Online | Similarity NLP Model Active");
        lblBotStatus.setFont(FONT_SUBTITLE);
        lblBotStatus.setForeground(COLOR_ACCENT_GREEN);
        
        headerInfo.add(lblBotName);
        headerInfo.add(lblBotStatus);
        chatHeader.add(headerInfo, BorderLayout.WEST);

        ModernButton btnClearHistory = new ModernButton("Clear History", new Color(0x31, 0x32, 0x44));
        btnClearHistory.setPreferredSize(new Dimension(120, 32));
        btnClearHistory.addActionListener(e -> {
            chatHistoryPanel.removeAll();
            chatHistoryPanel.revalidate();
            chatHistoryPanel.repaint();
        });
        chatHeader.add(btnClearHistory, BorderLayout.EAST);

        chatPanel.add(chatHeader, BorderLayout.NORTH);

        // Chat Dialog List
        chatPanel.add(chatScrollPane, BorderLayout.CENTER);

        // Chat Bottom Panel (Input & Quick suggestions)
        JPanel chatBottomContainer = new JPanel(new BorderLayout(10, 10));
        chatBottomContainer.setOpaque(false);
        chatBottomContainer.setBorder(new EmptyBorder(0, 25, 20, 25));

        // Quick Suggestions bar
        JPanel suggestionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        suggestionsPanel.setOpaque(false);
        String[] suggestions = {
                "What is Java?",
                "Tell me a joke.",
                "How does NLP work?",
                "What is cosine similarity?"
        };
        for (String sug : suggestions) {
            JButton btnSug = new JButton(sug);
            btnSug.setFont(FONT_SUBTITLE);
            btnSug.setForeground(COLOR_ACCENT_BLUE);
            btnSug.setBackground(COLOR_CARD_BG);
            btnSug.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(12, new Color(0x31, 0x32, 0x44)),
                    new EmptyBorder(5, 10, 5, 10)
            ));
            btnSug.setCursor(new Cursor(Cursor.HAND_CURSOR));
            btnSug.setFocusPainted(false);
            btnSug.setContentAreaFilled(false);
            btnSug.addActionListener(e -> {
                txtInputMessage.setText(""); // Reset placeholder if any
                txtInputMessage.setText(sug);
                sendMessage();
            });
            suggestionsPanel.add(btnSug);
        }
        chatBottomContainer.add(suggestionsPanel, BorderLayout.NORTH);

        // Message input bar
        JPanel inputBar = new JPanel(new BorderLayout(12, 0));
        inputBar.setOpaque(false);
        txtInputMessage.setPreferredSize(new Dimension(0, 42));
        inputBar.add(txtInputMessage, BorderLayout.CENTER);

        ModernButton btnSend = new ModernButton("Send Message", COLOR_ACCENT_BLUE);
        btnSend.setPreferredSize(new Dimension(140, 42));
        btnSend.addActionListener(e -> sendMessage());
        inputBar.add(btnSend, BorderLayout.EAST);

        chatBottomContainer.add(inputBar, BorderLayout.CENTER);
        chatPanel.add(chatBottomContainer, BorderLayout.SOUTH);

        mainPane.add(chatPanel, BorderLayout.CENTER);
    }

    private void sendMessage() {
        String query = txtInputMessage.getText().trim();
        if (query.isEmpty() || query.equals("Type your message here...")) {
            return;
        }

        // Add user text bubble
        addUserMessage(query);
        txtInputMessage.reset();

        // Process response asynchronously to keep UI fast & fluid
        SwingUtilities.invokeLater(() -> {
            String answer = chatbotEngine.generateResponse(query, knowledgeBase.getFaqs());
            addBotMessage(answer);
        });
    }

    private void addUserMessage(String text) {
        chatHistoryPanel.add(new ChatBubble(text, true));
        chatHistoryPanel.revalidate();
        chatHistoryPanel.repaint();
        scrollToBottom();
    }

    private void addBotMessage(String text) {
        chatHistoryPanel.add(new ChatBubble(text, false));
        chatHistoryPanel.revalidate();
        chatHistoryPanel.repaint();
        scrollToBottom();
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = chatScrollPane.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }

    private void trainBotAction() {
        String q = txtTrainQuestion.getText().trim();
        String a = txtTrainAnswer.getText().trim();

        if (q.isEmpty() || q.equals("e.g., What is your favorite hobby?")) {
            JOptionPane.showMessageDialog(this, "Please enter a valid training question.", "Training Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (a.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a training answer response.", "Training Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        knowledgeBase.addFaq(q, a);
        txtTrainQuestion.reset();
        txtTrainAnswer.setText("");
        
        saveAndRetrain();
        
        JOptionPane.showMessageDialog(this, 
                "Knowledge Base updated and bot successfully retrained!", 
                "Training Complete", 
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void loadAndTrain() {
        knowledgeBase.loadFromFile(new File(KNOWLEDGE_FILE));
        
        // If loaded FAQ list is empty, inject default educational FAQs
        if (knowledgeBase.getFaqs().isEmpty()) {
            knowledgeBase.addFaq("What is Java?", "Java is a popular, class-based, object-oriented programming language designed to have as few implementation dependencies as possible, letting developers 'write once, run anywhere' (WORA).");
            knowledgeBase.addFaq("How does Natural Language Processing work?", "Natural Language Processing (NLP) helps computers understand human language. It works by breaking down sentences into words (tokenization), removing common stop words, and using similarity algorithms like Cosine Similarity to find matching patterns.");
            knowledgeBase.addFaq("What is Cosine Similarity?", "Cosine Similarity is a metric used to measure how similar two vectors are. In NLP, documents/sentences are converted into numerical term-frequency vectors, and the cosine of the angle between them is computed to find semantic overlaps.");
            knowledgeBase.addFaq("What tasks are in this internship?", "This CodeAlpha internship includes tasks like Student Grade Tracker (Task 1), AI Chatbot (Task 3), and Hotel Reservation System (Task 4). You must complete at least two or three tasks to receive a certificate.");
            knowledgeBase.addFaq("Who made you?", "I was created by a developer using Java Swing to demonstrate advanced NLP and Rule-Based AI chat interactions.");
            knowledgeBase.saveToFile(new File(KNOWLEDGE_FILE));
        }

        chatbotEngine.train(knowledgeBase.getFaqs());
        refreshFaqSidebar();
    }

    private void saveAndRetrain() {
        knowledgeBase.saveToFile(new File(KNOWLEDGE_FILE));
        chatbotEngine.train(knowledgeBase.getFaqs());
        refreshFaqSidebar();
    }

    private void refreshFaqSidebar() {
        listFaqPanel.removeAll();
        lblFaqCount.setText("Trained FAQs: " + knowledgeBase.getFaqs().size());

        for (FAQ faq : knowledgeBase.getFaqs()) {
            JPanel card = new JPanel(new BorderLayout(5, 5));
            card.setBackground(COLOR_CARD_BG);
            card.setBorder(BorderFactory.createCompoundBorder(
                    new RoundedBorder(8, new Color(0x31, 0x32, 0x44)),
                    new EmptyBorder(8, 10, 8, 10)
            ));
            card.setMaximumSize(new Dimension(300, 70));
            card.setPreferredSize(new Dimension(280, 56));

            JLabel qLabel = new JLabel(truncateString(faq.getQuestion(), 36));
            qLabel.setFont(FONT_BODY_BOLD);
            qLabel.setForeground(COLOR_TEXT_PRIMARY);
            card.add(qLabel, BorderLayout.NORTH);

            JLabel aLabel = new JLabel(truncateString(faq.getAnswer(), 42));
            aLabel.setFont(FONT_SUBTITLE);
            aLabel.setForeground(COLOR_TEXT_MUTED);
            card.add(aLabel, BorderLayout.CENTER);

            // Double-click to load FAQ into training form for editing
            card.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2) {
                        txtTrainQuestion.setText(faq.getQuestion());
                        txtTrainAnswer.setText(faq.getAnswer());
                    }
                }
            });
            
            listFaqPanel.add(card);
            listFaqPanel.add(Box.createRigidArea(new Dimension(0, 8)));
        }

        listFaqPanel.revalidate();
        listFaqPanel.repaint();
    }

    private String truncateString(String s, int len) {
        if (s.length() <= len) return s;
        return s.substring(0, len - 3) + "...";
    }

    // ==========================================
    // INNER CLASSES: MODELS, NLP ENGINE, AND UI
    // ==========================================

    // Simple FAQ Data Structure
    public static class FAQ implements Serializable {
        private final String question;
        private final String answer;

        public FAQ(String question, String answer) {
            this.question = question;
            this.answer = answer;
        }

        public String getQuestion() { return question; }
        public String getAnswer() { return answer; }
    }

    // Persistence Layer
    public static class KnowledgeBase {
        private final List<FAQ> faqs = new ArrayList<>();

        public List<FAQ> getFaqs() { return faqs; }

        public void addFaq(String q, String a) {
            // Remove existing duplicate questions
            faqs.removeIf(faq -> faq.getQuestion().equalsIgnoreCase(q));
            faqs.add(new FAQ(q, a));
        }

        public void saveToFile(File file) {
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
                oos.writeObject(faqs);
            } catch (IOException e) {
                System.err.println("Error saving knowledge base: " + e.getMessage());
            }
        }

        @SuppressWarnings("unchecked")
        public void loadFromFile(File file) {
            if (!file.exists()) return;
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                List<FAQ> loaded = (List<FAQ>) ois.readObject();
                faqs.clear();
                faqs.addAll(loaded);
            } catch (Exception e) {
                System.err.println("Error loading knowledge base: " + e.getMessage());
            }
        }
    }

    // Custom Natural Language Processing & Vector Space Engine
    public static class ChatbotEngine {
        // Words to ignore to improve keyword matching quality
        private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
                "a", "an", "the", "and", "or", "but", "if", "then", "of", "at", "by", "for", "with",
                "about", "to", "in", "on", "is", "are", "was", "were", "am", "be", "been", "do", "does",
                "did", "have", "has", "had", "what", "how", "why", "where", "who", "which", "whose",
                "can", "could", "will", "would", "shall", "should", "you", "your", "my", "me", "i"
        ));

        // Vocabulary of all unique terms across all FAQs
        private final List<String> vocabulary = new ArrayList<>();
        // FAQ documents tokenized
        private final List<List<String>> tokenizedQuestions = new ArrayList<>();
        // IDF score for each word in vocabulary
        private final Map<String, Double> idfMap = new HashMap<>();
        // Trained question TF-IDF vectors
        private final List<double[]> questionVectors = new ArrayList<>();

        public void train(List<FAQ> faqs) {
            vocabulary.clear();
            tokenizedQuestions.clear();
            idfMap.clear();
            questionVectors.clear();

            if (faqs.isEmpty()) return;

            // 1. Tokenize all questions
            for (FAQ faq : faqs) {
                List<String> tokens = preprocess(faq.getQuestion());
                tokenizedQuestions.add(tokens);
                for (String token : tokens) {
                    if (!vocabulary.contains(token)) {
                        vocabulary.add(token);
                    }
                }
            }

            // 2. Compute IDF for each vocabulary word
            int N = faqs.size();
            for (String term : vocabulary) {
                int count = 0;
                for (List<String> doc : tokenizedQuestions) {
                    if (doc.contains(term)) {
                        count++;
                    }
                }
                // IDF formula: log(1 + N/df)
                double idf = Math.log(1.0 + ((double) N / count));
                idfMap.put(term, idf);
            }

            // 3. Build TF-IDF vectors for each trained question
            for (List<String> doc : tokenizedQuestions) {
                questionVectors.add(calculateTfidfVector(doc));
            }
        }

        // Main chatbot responder
        public String generateResponse(String rawQuery, List<FAQ> faqs) {
            String cleanQuery = rawQuery.toLowerCase().trim();

            // --- RULE-BASED LAYER ---
            if (Pattern.matches(".*\\b(hello|hi|hey|hola|greetings)\\b.*", cleanQuery)) {
                String[] replies = {
                        "Hello there! How can I help you today?",
                        "Hi! Great to meet you. What can I do for you?",
                        "Hey! Hope you are doing well. Ask me anything!"
                };
                return selectRandom(replies);
            }
            if (Pattern.matches(".*\\b(how are you|how's it going|how do you do)\\b.*", cleanQuery)) {
                return "I'm doing excellent, thank you! I'm ready to answer any questions you have.";
            }
            if (Pattern.matches(".*\\b(joke|make me laugh|tell a joke)\\b.*", cleanQuery)) {
                String[] jokes = {
                        "Why do Java developers wear glasses? Because they don't C#!",
                        "How many programmers does it take to change a light bulb? None, that's a hardware problem.",
                        "What is a programmer's favorite hangout place? Foo Bar!",
                        "There are 10 types of people in the world: those who understand binary, and those who don't."
                };
                return selectRandom(jokes);
            }
            if (Pattern.matches(".*\\b(time|current time|what time)\\b.*", cleanQuery)) {
                return "The current local time is: " + new SimpleDateFormat("hh:mm a").format(new Date());
            }
            if (Pattern.matches(".*\\b(date|today|day)\\b.*", cleanQuery)) {
                return "Today's date is: " + new SimpleDateFormat("EEEE, MMMM dd, yyyy").format(new Date());
            }
            if (Pattern.matches(".*\\b(help|capabilities|what can you do)\\b.*", cleanQuery)) {
                return "I can answer frequently asked questions about Java, NLP, and Cosine Similarity. " +
                        "You can also ask me for the current time, tell a joke, or expand my knowledge base by training me in the left panel!";
            }

            // --- NLP SIMILARITY LAYER (TF-IDF + Cosine Similarity) ---
            if (faqs.isEmpty() || vocabulary.isEmpty()) {
                return "I don't have any trained FAQs in my brain yet! Please train me using the panel on the left.";
            }

            List<String> queryTokens = preprocess(rawQuery);
            if (queryTokens.isEmpty()) {
                return "I couldn't process that query. Try typing something with letters or keywords.";
            }

            double[] queryVector = calculateTfidfVector(queryTokens);
            double maxSimilarity = -1.0;
            int bestMatchIndex = -1;

            for (int i = 0; i < questionVectors.size(); i++) {
                double sim = cosineSimilarity(queryVector, questionVectors.get(i));
                if (sim > maxSimilarity) {
                    maxSimilarity = sim;
                    bestMatchIndex = i;
                }
            }

            // Cosine Similarity Threshold: 0.25 (to prevent weak/random matching)
            if (maxSimilarity >= 0.25 && bestMatchIndex != -1) {
                return faqs.get(bestMatchIndex).getAnswer();
            }

            // Fallback response if no rules or FAQs matched
            String[] fallbacks = {
                    "I am not sure I understand that completely. Could you try rephrasing?",
                    "That question isn't in my training set yet. Feel free to teach me the answer in the sidebar!",
                    "Interesting question! I don't have an answer for that yet. Try adding it to my Knowledge Base.",
                    "I don't have a trained response for that. Could you ask something else, or teach me a reply?"
            };
            return selectRandom(fallbacks);
        }

        // Tokenizes, removes punctuation, lowercases, and removes stop words
        private List<String> preprocess(String text) {
            String clean = text.toLowerCase()
                    .replaceAll("[^a-zA-Z0-9\\s]", " ")
                    .replaceAll("\\s+", " ");
            
            String[] words = clean.split(" ");
            List<String> filtered = new ArrayList<>();
            for (String w : words) {
                String stem = stemWord(w.trim());
                if (!stem.isEmpty() && !STOP_WORDS.contains(stem)) {
                    filtered.add(stem);
                }
            }
            return filtered;
        }

        // Extremely simple stemmer (strip common suffixes to normalize matching stems)
        private String stemWord(String word) {
            if (word.length() <= 3) return word;
            if (word.endsWith("ing")) return word.substring(0, word.length() - 3);
            if (word.endsWith("ies")) return word.substring(0, word.length() - 3) + "y";
            if (word.endsWith("es")) return word.substring(0, word.length() - 2);
            if (word.endsWith("ed")) return word.substring(0, word.length() - 2);
            if (word.endsWith("s") && !word.endsWith("ss")) return word.substring(0, word.length() - 1);
            return word;
        }

        // Vectorizer: Computes TF-IDF vector of a tokenized document
        private double[] calculateTfidfVector(List<String> docTokens) {
            double[] vector = new double[vocabulary.size()];
            
            // Calculate Term Frequency (TF)
            Map<String, Integer> tfMap = new HashMap<>();
            for (String t : docTokens) {
                tfMap.put(t, tfMap.getOrDefault(t, 0) + 1);
            }

            for (int i = 0; i < vocabulary.size(); i++) {
                String term = vocabulary.get(i);
                if (tfMap.containsKey(term)) {
                    double tf = tfMap.get(term);
                    double idf = idfMap.getOrDefault(term, 0.0);
                    vector[i] = tf * idf;
                } else {
                    vector[i] = 0.0;
                }
            }
            return vector;
        }

        // Cosine Similarity: (A • B) / (||A|| * ||B||)
        private double cosineSimilarity(double[] vecA, double[] vecB) {
            double dotProduct = 0.0;
            double normA = 0.0;
            double normB = 0.0;

            for (int i = 0; i < vecA.length; i++) {
                dotProduct += vecA[i] * vecB[i];
                normA += Math.pow(vecA[i], 2);
                normB += Math.pow(vecB[i], 2);
            }

            if (normA == 0.0 || normB == 0.0) {
                return 0.0;
            }

            return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
        }

        private String selectRandom(String[] arr) {
            return arr[new Random().nextInt(arr.length)];
        }
    }

    // Custom Rounded Border for JTextFields/JTextAreas
    public static class RoundedBorder extends AbstractBorder {
        private final int radius;
        private final Color color;

        public RoundedBorder(int radius, Color color) {
            this.radius = radius;
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, width - 1, height - 1, radius, radius));
            g2.dispose();
        }
    }

    // Modern Bubble Message Layout
    public static class ChatBubble extends JPanel {
        public ChatBubble(String text, boolean isUser) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(8, 12, 8, 12));

            // Inner message card
            JPanel bubbleCard = new JPanel(new BorderLayout(5, 5)) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (isUser) {
                        g2.setColor(COLOR_ACCENT_BLUE);
                    } else {
                        g2.setColor(COLOR_CARD_BG);
                    }
                    g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            bubbleCard.setOpaque(false);
            bubbleCard.setBorder(new EmptyBorder(10, 14, 10, 14));

            // Sender header label
            JLabel lblSender = new JLabel(isUser ? "You" : "Aegis AI");
            lblSender.setFont(FONT_BODY_BOLD);
            lblSender.setForeground(isUser ? new Color(0x11, 0x11, 0x1B) : COLOR_ACCENT_PURPLE);
            bubbleCard.add(lblSender, BorderLayout.NORTH);

            // Message text area (auto-wraps)
            JTextArea areaText = new JTextArea(text);
            areaText.setFont(FONT_BODY);
            areaText.setForeground(isUser ? new Color(0x11, 0x11, 0x1B) : COLOR_TEXT_PRIMARY);
            areaText.setLineWrap(true);
            areaText.setWrapStyleWord(true);
            areaText.setEditable(false);
            areaText.setOpaque(false);
            areaText.setFocusable(false);
            bubbleCard.add(areaText, BorderLayout.CENTER);

            // Size constraints so speech bubbles don't span full width unnecessarily
            int maxWidth = 500;
            // Basic wrap threshold computation (approx 7.5px per character)
            int calculatedWidth = Math.max(180, Math.min(maxWidth, text.length() * 8 + 30));
            int calculatedHeight = (text.length() / (calculatedWidth / 8) + 2) * 22 + 25;
            bubbleCard.setPreferredSize(new Dimension(calculatedWidth, calculatedHeight));
            bubbleCard.setMinimumSize(new Dimension(150, 48));

            // Align bubble right for user, left for bot
            JPanel alignPanel = new JPanel(new FlowLayout(isUser ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            alignPanel.setOpaque(false);
            alignPanel.add(bubbleCard);

            add(alignPanel, BorderLayout.CENTER);
        }
    }

    // Modern Text Field (Inherits customized design)
    public static class ModernTextField extends JTextField implements FocusListener {
        private final String placeholder;
        private boolean isShowingPlaceholder;
        private static final Color BORDER_COLOR = new Color(0x31, 0x32, 0x44);
        private static final Color BORDER_FOCUS_COLOR = COLOR_ACCENT_BLUE;

        public ModernTextField(String placeholder) {
            this.placeholder = placeholder;
            this.isShowingPlaceholder = true;
            
            setOpaque(false);
            setForeground(COLOR_TEXT_MUTED);
            setText(placeholder);
            setFont(FONT_BODY);
            setMargin(new Insets(8, 12, 8, 12));
            setCaretColor(COLOR_TEXT_PRIMARY);
            
            setBorder(new EmptyBorder(8, 12, 8, 12));
            addFocusListener(this);
        }

        @Override
        public String getText() {
            return isShowingPlaceholder ? "" : super.getText();
        }

        @Override
        public void setText(String t) {
            super.setText(t);
            if (t != null && !t.isEmpty()) {
                isShowingPlaceholder = false;
                setForeground(COLOR_TEXT_PRIMARY);
            } else {
                reset();
            }
        }

        public void reset() {
            isShowingPlaceholder = true;
            setText("");
            super.setText(placeholder);
            setForeground(COLOR_TEXT_MUTED);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            g2.setColor(COLOR_INPUT_BG);
            g2.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            
            if (hasFocus()) {
                g2.setColor(BORDER_FOCUS_COLOR);
                g2.setStroke(new BasicStroke(1.5f));
            } else {
                g2.setColor(BORDER_COLOR);
                g2.setStroke(new BasicStroke(1.0f));
            }
            g2.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 10, 10));
            
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public void focusGained(FocusEvent e) {
            if (isShowingPlaceholder) {
                isShowingPlaceholder = false;
                super.setText("");
                setForeground(COLOR_TEXT_PRIMARY);
            }
            repaint();
        }

        @Override
        public void focusLost(FocusEvent e) {
            if (super.getText().isEmpty()) {
                reset();
            }
            repaint();
        }
    }

    // Modern styled Button (Rounded and hover-reactive)
    public static class ModernButton extends JButton {
        private final Color baseColor;
        private final Color hoverColor;
        private boolean isHovered = false;

        public ModernButton(String text, Color baseColor) {
            super(text);
            this.baseColor = baseColor;
            
            int r = Math.max(0, Math.min(255, baseColor.getRed() + 20));
            int g = Math.max(0, Math.min(255, baseColor.getGreen() + 20));
            int b = Math.max(0, Math.min(255, baseColor.getBlue() + 20));
            this.hoverColor = new Color(r, g, b);

            setOpaque(false);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setForeground(new Color(0x11, 0x11, 0x1B)); // dark text on bright button
            setFont(FONT_BODY_BOLD);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(140, 36));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    setForeground(COLOR_TEXT_PRIMARY);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    setForeground(new Color(0x11, 0x11, 0x1B));
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            if (isHovered) {
                g2.setColor(hoverColor);
            } else {
                g2.setColor(baseColor);
            }
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Main Method
    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale", "1.0");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            ChatbotApp app = new ChatbotApp();
            app.setVisible(true);
        });
    }
}
