package edu.neu;

import org.neo4j.driver.*;
import org.neo4j.driver.Record;

/**
 * HW4 Part 7 – Neo4j Knowledge Graph
 *
 * Domain: Stack Overflow Q&A graph (Neo4j / Cypher questions)
 * Nodes : Question, Answer, User, Tag
 * Edges : ASKED, ANSWERED, TAGGED, PROVIDED
 *
 * 3 Cypher Retrievals:
 *   1. All Questions tagged "neo4j"
 *   2. All Questions asked by each User (with question count)
 *   3. Accepted Answers with their Questions
 */
public class KnowledgeGraphApp implements AutoCloseable {

    // ── Connection ──────────────────────────────────────────────────────────
    private static final String URI      = "neo4j+s://09f367a4.databases.neo4j.io";
    private static final String USERNAME = "09f367a4";
    private static final String PASSWORD = "qGf5eZhLze7UW4A9Bf4DqymdpU-yq-JfzyAgqaA7jcA";

    private final Driver driver;

    public KnowledgeGraphApp() {
        driver = GraphDatabase.driver(URI, AuthTokens.basic(USERNAME, PASSWORD));
        driver.verifyConnectivity();
        System.out.println("✓ Connected to Neo4j Aura");
    }

    @Override
    public void close() {
        driver.close();
    }

    // ── 1. Build the graph ──────────────────────────────────────────────────

    public void clearGraph() {
        try (Session session = driver.session()) {
            session.run("MATCH (n) DETACH DELETE n");
            System.out.println("✓ Graph cleared");
        }
    }

    public void createGraph() {
        try (Session session = driver.session()) {

            // ── Tags ──────────────────────────────────────────────────────
            session.run("MERGE (:Tag {name:'neo4j',    tag_id:1679})");
            session.run("MERGE (:Tag {name:'cypher',   tag_id:1682})");
            session.run("MERGE (:Tag {name:'neo4j-apoc', tag_id:1684})");
            session.run("MERGE (:Tag {name:'json',     tag_id:1770})");

            // ── Users ─────────────────────────────────────────────────────
            session.run("MERGE (:User {user_id:14996191, display_name:'Anu'})");
            session.run("MERGE (:User {user_id:12564995, display_name:'Emmanuel Sunday'})");
            session.run("MERGE (:User {user_id:4527149,  display_name:'CdVr'})");
            session.run("MERGE (:User {user_id:2236092,  display_name:'schernichkin'})");
            session.run("MERGE (:User {user_id:7371893,  display_name:'jose_bacoy'})");

            // ── Questions ─────────────────────────────────────────────────
            session.run("""
                MERGE (:Question {
                    question_id: 65697972,
                    title: 'Create graph from recursive JSON data using apoc.load.json and use UNWIND and FOREACH for setting property',
                    view_count: 70,
                    answer_count: 1,
                    creation_date: 1610525782
                })""");

            session.run("""
                MERGE (:Question {
                    question_id: 65697147,
                    title: 'Specify a certain column as id values in Neo4j Spark connector',
                    view_count: 30,
                    answer_count: 0,
                    creation_date: 1610521682
                })""");

            session.run("""
                MERGE (:Question {
                    question_id: 65690692,
                    title: 'Unwind with Multiple OPTIONAL MATCH returns duplicates',
                    view_count: 24,
                    answer_count: 4,
                    creation_date: 1610479404
                })""");

            session.run("""
                MERGE (:Question {
                    question_id: 69272255,
                    title: 'Return biggest fan of a tag neo4j',
                    view_count: 12,
                    answer_count: 1,
                    creation_date: 1632241098
                })""");

            session.run("""
                MERGE (:Question {
                    question_id: 69273945,
                    title: 'How to take a subgraph of a certain depth starting from a certain vertex in Neo4j',
                    view_count: 8,
                    answer_count: 0,
                    creation_date: 1632249176
                })""");

            session.run("""
                MERGE (:Question {
                    question_id: 68783594,
                    title: 'neo4j cypher to delete and upsert relationship in single query using UNWIND',
                    view_count: 16,
                    answer_count: 0,
                    creation_date: 1628946676
                })""");

            // ── Answers ───────────────────────────────────────────────────
            session.run("""
                MERGE (:Answer {
                    answer_id: 65954158,
                    score: 0,
                    is_accepted: true,
                    link: 'https://stackoverflow.com/a/65954158'
                })""");

            session.run("""
                MERGE (:Answer {
                    answer_id: 69272967,
                    score: 1,
                    is_accepted: true,
                    link: 'https://stackoverflow.com/a/69272967'
                })""");

            System.out.println("✓ Nodes created");

            // ── Relationships ─────────────────────────────────────────────

            // User ASKED Question
            session.run("""
                MATCH (u:User {user_id:14996191}), (q:Question {question_id:65697972})
                MERGE (u)-[:ASKED]->(q)""");

            session.run("""
                MATCH (u:User {user_id:12564995}), (q:Question {question_id:65690692})
                MERGE (u)-[:ASKED]->(q)""");

            session.run("""
                MATCH (u:User {user_id:4527149}), (q:Question {question_id:68783594})
                MERGE (u)-[:ASKED]->(q)""");

            session.run("""
                MATCH (u:User {user_id:2236092}), (q:Question {question_id:69273945})
                MERGE (u)-[:ASKED]->(q)""");

            // User PROVIDED Answer
            session.run("""
                MATCH (u:User {user_id:14996191}), (a:Answer {answer_id:65954158})
                MERGE (u)-[:PROVIDED]->(a)""");

            // Answer ANSWERED Question
            session.run("""
                MATCH (a:Answer {answer_id:65954158}), (q:Question {question_id:65697972})
                MERGE (a)-[:ANSWERED]->(q)""");

            session.run("""
                MATCH (a:Answer {answer_id:69272967}), (q:Question {question_id:69272255})
                MERGE (a)-[:ANSWERED]->(q)""");

            // Question TAGGED Tag
            session.run("""
                MATCH (q:Question {question_id:65697972}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");
            session.run("""
                MATCH (q:Question {question_id:65697972}), (t:Tag {name:'cypher'})
                MERGE (q)-[:TAGGED]->(t)""");
            session.run("""
                MATCH (q:Question {question_id:65697972}), (t:Tag {name:'neo4j-apoc'})
                MERGE (q)-[:TAGGED]->(t)""");
            session.run("""
                MATCH (q:Question {question_id:65697972}), (t:Tag {name:'json'})
                MERGE (q)-[:TAGGED]->(t)""");

            session.run("""
                MATCH (q:Question {question_id:65697147}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");

            session.run("""
                MATCH (q:Question {question_id:65690692}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");
            session.run("""
                MATCH (q:Question {question_id:65690692}), (t:Tag {name:'cypher'})
                MERGE (q)-[:TAGGED]->(t)""");

            session.run("""
                MATCH (q:Question {question_id:69272255}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");

            session.run("""
                MATCH (q:Question {question_id:69273945}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");

            session.run("""
                MATCH (q:Question {question_id:68783594}), (t:Tag {name:'neo4j'})
                MERGE (q)-[:TAGGED]->(t)""");
            session.run("""
                MATCH (q:Question {question_id:68783594}), (t:Tag {name:'cypher'})
                MERGE (q)-[:TAGGED]->(t)""");

            System.out.println("✓ Relationships created");
        }
    }

    // ── 2. Three Cypher Retrievals ─────────────────────────────────────────

    /**
     * Retrieval 1: Find all Questions tagged with "neo4j", ordered by view count.
     *
     * Cypher:
     *   MATCH (q:Question)-[:TAGGED]->(t:Tag {name:'neo4j'})
     *   RETURN q.title AS title, q.view_count AS views, q.answer_count AS answers
     *   ORDER BY q.view_count DESC
     */
    public void retrieval1_QuestionsByTag() {
        System.out.println("\n========================================");
        System.out.println("Retrieval 1: Questions tagged 'neo4j'");
        System.out.println("========================================");
        System.out.println("Cypher:");
        System.out.println("  MATCH (q:Question)-[:TAGGED]->(t:Tag {name:'neo4j'})");
        System.out.println("  RETURN q.title, q.view_count, q.answer_count");
        System.out.println("  ORDER BY q.view_count DESC");
        System.out.println("----------------------------------------");

        try (Session session = driver.session()) {
            Result result = session.run("""
                MATCH (q:Question)-[:TAGGED]->(t:Tag {name:'neo4j'})
                RETURN q.title AS title, q.view_count AS views, q.answer_count AS answers
                ORDER BY q.view_count DESC
                """);

            int i = 1;
            while (result.hasNext()) {
                Record r = result.next();
                System.out.printf("[%d] Views:%-4d | Answers:%-2d | %s%n",
                    i++,
                    r.get("views").asInt(),
                    r.get("answers").asInt(),
                    r.get("title").asString());
            }
        }
    }

    /**
     * Retrieval 2: Find each User and the Questions they asked.
     *
     * Cypher:
     *   MATCH (u:User)-[:ASKED]->(q:Question)
     *   RETURN u.display_name AS user, collect(q.title) AS questions, count(q) AS total
     *   ORDER BY total DESC
     */
    public void retrieval2_UserQuestions() {
        System.out.println("\n========================================");
        System.out.println("Retrieval 2: Users and Questions They Asked");
        System.out.println("========================================");
        System.out.println("Cypher:");
        System.out.println("  MATCH (u:User)-[:ASKED]->(q:Question)");
        System.out.println("  RETURN u.display_name, collect(q.title) AS questions, count(q) AS total");
        System.out.println("  ORDER BY total DESC");
        System.out.println("----------------------------------------");

        try (Session session = driver.session()) {
            Result result = session.run("""
                MATCH (u:User)-[:ASKED]->(q:Question)
                RETURN u.display_name AS user,
                       collect(q.title) AS questions,
                       count(q) AS total
                ORDER BY total DESC
                """);

            while (result.hasNext()) {
                Record r = result.next();
                System.out.printf("User: %-20s | Total Questions: %d%n",
                    r.get("user").asString(),
                    r.get("total").asInt());
                r.get("questions").asList().forEach(q ->
                    System.out.println("   → " + q));
            }
        }
    }

    /**
     * Retrieval 3: Find Questions with accepted answers and the User who answered them.
     *
     * Cypher:
     *   MATCH (u:User)-[:PROVIDED]->(a:Answer {is_accepted:true})-[:ANSWERED]->(q:Question)
     *   RETURN q.title AS question, u.display_name AS answerer, a.score AS score
     *   ORDER BY a.score DESC
     */
    public void retrieval3_AcceptedAnswers() {
        System.out.println("\n========================================");
        System.out.println("Retrieval 3: Accepted Answers with Answerers");
        System.out.println("========================================");
        System.out.println("Cypher:");
        System.out.println("  MATCH (u:User)-[:PROVIDED]->(a:Answer {is_accepted:true})-[:ANSWERED]->(q:Question)");
        System.out.println("  RETURN q.title, u.display_name AS answerer, a.score");
        System.out.println("  ORDER BY a.score DESC");
        System.out.println("----------------------------------------");

        try (Session session = driver.session()) {
            Result result = session.run("""
                MATCH (u:User)-[:PROVIDED]->(a:Answer {is_accepted:true})-[:ANSWERED]->(q:Question)
                RETURN q.title AS question,
                       u.display_name AS answerer,
                       a.score AS score
                ORDER BY a.score DESC
                """);

            while (result.hasNext()) {
                Record r = result.next();
                System.out.printf("Score:%-3d | Answerer: %-20s | Q: %s%n",
                    r.get("score").asInt(),
                    r.get("answerer").asString(),
                    r.get("question").asString());
            }
        }
    }

    // ── Main ───────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        try (KnowledgeGraphApp app = new KnowledgeGraphApp()) {

            System.out.println("\n=== Building Knowledge Graph ===");
            app.clearGraph();
            app.createGraph();

            System.out.println("\n=== Running Cypher Retrievals ===");
            app.retrieval1_QuestionsByTag();
            app.retrieval2_UserQuestions();
            app.retrieval3_AcceptedAnswers();

            System.out.println("\n✓ Done. Open Neo4j Browser and run:");
            System.out.println("  MATCH (n) RETURN n  (to see full graph)");

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
