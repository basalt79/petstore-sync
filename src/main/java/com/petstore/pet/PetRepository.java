package com.petstore.pet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Updates;
import com.petstore.pet.model.Pet;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import java.util.ArrayList;
import java.util.List;

public class PetRepository {

    private static final JsonWriterSettings RELAXED = JsonWriterSettings.builder()
            .outputMode(JsonMode.RELAXED).build();

    private final MongoCollection<Document> collection;
    private final ObjectMapper mapper;

    public PetRepository(MongoDatabase db, ObjectMapper mapper) {
        this.collection = db.getCollection("pets");
        this.mapper = mapper;
    }

    public void insert(Pet pet) {
        try {
            collection.insertOne(Document.parse(mapper.writeValueAsString(pet)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Pet findById(long petId) {
        Document doc = collection.find(Filters.eq("id", petId)).first();
        return toEntity(doc);
    }

    public List<Pet> findByStatus(String status) {
        List<Pet> result = new ArrayList<>();
        collection.find(Filters.eq("status", status))
                .forEach(doc -> result.add(toEntity(doc)));
        return result;
    }

    public List<Pet> findByTags(List<String> tagNames) {
        List<Pet> result = new ArrayList<>();
        collection.find(Filters.in("tags.name", tagNames))
                .forEach(doc -> result.add(toEntity(doc)));
        return result;
    }

    public boolean updateById(Pet pet) {
        try {
            Document update = Document.parse(mapper.writeValueAsString(pet));
            update.remove("_id");
            // photoBase64 is managed exclusively by the upload endpoint — preserve it on PUT
            if (!update.containsKey("photoBase64")) {
                Document existing = collection.find(Filters.eq("id", pet.getId()))
                        .projection(Projections.include("photoBase64")).first();
                if (existing != null && existing.containsKey("photoBase64")) {
                    update.put("photoBase64", existing.get("photoBase64"));
                }
            }
            var result = collection.replaceOne(Filters.eq("id", pet.getId()), update);
            return result.getMatchedCount() > 0;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public boolean updateNameAndStatus(long petId, String name, String status) {
        var updates = new ArrayList<org.bson.conversions.Bson>();
        if (name != null) updates.add(Updates.set("name", name));
        if (status != null) updates.add(Updates.set("status", status));
        if (updates.isEmpty()) return true;
        var result = collection.updateOne(Filters.eq("id", petId), Updates.combine(updates));
        return result.getMatchedCount() > 0;
    }

    public boolean updatePhotoBase64(long petId, String base64) {
        var result = collection.updateOne(
                Filters.eq("id", petId), Updates.set("photoBase64", base64));
        return result.getMatchedCount() > 0;
    }

    public boolean deleteById(long petId) {
        var result = collection.deleteOne(Filters.eq("id", petId));
        return result.getDeletedCount() > 0;
    }

    private Pet toEntity(Document doc) {
        if (doc == null) return null;
        try {
            doc.remove("_id");
            return mapper.readValue(doc.toJson(RELAXED), Pet.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
