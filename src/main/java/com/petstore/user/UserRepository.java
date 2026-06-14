package com.petstore.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.petstore.user.model.User;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

public class UserRepository {

    private static final JsonWriterSettings RELAXED = JsonWriterSettings.builder()
            .outputMode(JsonMode.RELAXED).build();

    private final MongoCollection<Document> collection;
    private final ObjectMapper mapper;

    public UserRepository(MongoDatabase db, ObjectMapper mapper) {
        this.collection = db.getCollection("users");
        this.mapper = mapper;
    }

    public void insert(User user) {
        try {
            collection.insertOne(Document.parse(mapper.writeValueAsString(user)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public User findByUsername(String username) {
        Document doc = collection.find(Filters.eq("username", username)).first();
        return toEntity(doc);
    }

    public boolean updateByUsername(String username, User user) {
        try {
            Document update = Document.parse(mapper.writeValueAsString(user));
            update.remove("_id");
            var result = collection.replaceOne(Filters.eq("username", username), update);
            return result.getMatchedCount() > 0;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public boolean deleteByUsername(String username) {
        var result = collection.deleteOne(Filters.eq("username", username));
        return result.getDeletedCount() > 0;
    }

    private User toEntity(Document doc) {
        if (doc == null) return null;
        try {
            doc.remove("_id");
            return mapper.readValue(doc.toJson(RELAXED), User.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
