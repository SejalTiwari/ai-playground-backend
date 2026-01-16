package com.ai.SpringAiDemo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Service
public class AiGameService {

    private static final Logger logger = LoggerFactory.getLogger(AiGameService.class);

    private final ChatModel chatModel;

    private String secretObject;
    private int attempts;
    private static final int MAX_ATTEMPTS = 5;

    // Per-round lock
    private final Set<SuperCategory> usedSuperCategories =
            EnumSet.noneOf(SuperCategory.class);

    // Per-session (app-level) object history
    private final Set<String> usedObjects = new HashSet<>();

    public AiGameService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    // ---------------- START FIRST GAME ----------------

    public String startGame() {
        usedObjects.clear();
        return startNewRound(true);
    }

    // ---------------- NEXT ROUND ----------------

    public String nextRound() {
        if (secretObject == null && usedObjects.isEmpty()) {
            return startGame();
        }
        return startNewRound(false);
    }

    // ---------------- CORE ROUND START ----------------

    private String startNewRound(boolean firstGame) {

        attempts = 0;
        usedSuperCategories.clear();

        secretObject = pickNewUniqueObject();

        logger.info("Secret object: {}", secretObject);

        String hint = chatModel.call("""
        The secret object is: %s
        Give ONE indirect hint.
        Do NOT reveal the object.
        One sentence only.
        """.formatted(secretObject)).trim();

        return """
        %s
        💡 Hint: %s
        You have %d attempts.
        """.formatted(
                firstGame ? "🎮 Game started!" : "▶️ New round started!",
                hint,
                MAX_ATTEMPTS
        );
    }

    // ---------------- ASK QUESTION ----------------

    public String askQuestion(String question) {

        if (secretObject == null) {
            return "❌ Start the game first.";
        }

        QuestionCategory category = classifyQuestion(question);
        SuperCategory superCategory = toSuperCategory(category);

        if (usedSuperCategories.contains(superCategory)) {
            return "⚠️ You already asked about this aspect (" +
                    superCategory + "). Ask something different.";
        }

        usedSuperCategories.add(superCategory);

        String reply = chatModel.call("""
        You are running a guessing game.

        Secret object: %s
        Question: "%s"

        Rules:
        - Answer ONLY Yes, No, or Maybe
        - Say Yes ONLY if essential

        One word only.
        """.formatted(secretObject, question)).trim();

        attempts++;

        if (attempts >= MAX_ATTEMPTS) {
            String ans = secretObject;
            secretObject = null;
            return "🤖 " + reply + "\n❌ You lost! Answer was: " + ans +
                    "\n➡️ Click 'Next Round' to continue.";
        }

        return "🤖 " + reply + " | Remaining: " + (MAX_ATTEMPTS - attempts);
    }

    // ---------------- GUESS ----------------

    public String guess(String guess) {

        if (secretObject == null) {
            return "❌ No active round.";
        }

        if (guess.toLowerCase().contains(secretObject)) {
            secretObject = null;
            return "🎉 Correct! You won!\n➡️ Click 'Next Round' to continue.";
        }

        attempts++;

        if (attempts >= MAX_ATTEMPTS) {
            String ans = secretObject;
            secretObject = null;
            return "❌ Wrong. You lost! Answer was: " + ans +
                    "\n➡️ Click 'Next Round' to continue.";
        }

        return "❌ Wrong guess. Remaining: " + (MAX_ATTEMPTS - attempts);
    }

    // ---------------- OBJECT PICKER ----------------

    private String pickNewUniqueObject() {

        String prompt = """
    Pick ONE random physical, non-living object from everyday life.

    Rules:
    - The object must be tangible
    - It does NOT need to be common or easy
    - Avoid very obvious objects (phone, laptop, car, umbrella)
    - Do NOT repeat any of these objects: %s
    - Choose something from a wide range (tools, household items,
      stationery, outdoor items, mechanical parts, accessories)

    Reply ONLY with the object name.
    One or two words max.
    No explanation.
    """.formatted(String.join(", ", usedObjects));

        String obj;
        do {
            obj = chatModel.call(prompt).trim().toLowerCase();
        } while (usedObjects.contains(obj));

        usedObjects.add(obj);
        return obj;
    }


    // ---------------- CLASSIFICATION ----------------

    private QuestionCategory classifyQuestion(String question) {
        try {
            return QuestionCategory.valueOf(chatModel.call("""
            Categorize the question into ONE category:

            POWER, SMARTNESS, FUNCTIONALITY,
            SIZE, SHAPE, MATERIAL, FLEXIBILITY, WEIGHT,
            WATER, TEMPERATURE, FIRE, WEATHER,
            MOVEMENT, SOUND, LIGHT, VIBRATION,
            USAGE, FREQUENCY, INTERACTION,
            LOCATION, STORAGE, MOBILITY,
            OWNERSHIP, LIVING, PET_RELATED,
            SAFETY, VALUE, CLEANLINESS,
            SOCIAL, EMOTION, GAMING, TIME,
            OTHER

            Question: "%s"
            Reply ONLY category name.
            """.formatted(question)).trim().toUpperCase());
        } catch (Exception e) {
            return QuestionCategory.OTHER;
        }
    }

    // ---------------- SUPER CATEGORY MAP ----------------

    private SuperCategory toSuperCategory(QuestionCategory c) {
        return switch (c) {
            case POWER, SMARTNESS, FUNCTIONALITY -> SuperCategory.POWER_TECH;
            case SIZE, SHAPE, MATERIAL, FLEXIBILITY, WEIGHT -> SuperCategory.PHYSICAL_FORM;
            case WATER, TEMPERATURE, FIRE, WEATHER -> SuperCategory.ENVIRONMENT;
            case MOVEMENT, SOUND, LIGHT, VIBRATION -> SuperCategory.BEHAVIOR;
            case USAGE, FREQUENCY, INTERACTION -> SuperCategory.USAGE_CONTEXT;
            case LOCATION, STORAGE, MOBILITY -> SuperCategory.LOCATION_CONTEXT;
            case OWNERSHIP, LIVING, PET_RELATED, CLOTHING, FOOD_RELATED -> SuperCategory.LIFE_OWNERSHIP;
            case SAFETY, VALUE, CLEANLINESS, DURABILITY -> SuperCategory.SAFETY_VALUE;
            case SOCIAL, EMOTION, GAMING -> SuperCategory.SOCIAL_FUN;
            case TIME -> SuperCategory.TIME_BASED;
            default -> SuperCategory.OTHER;
        };
    }
}
