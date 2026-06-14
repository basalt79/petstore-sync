package com.petstore.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.petstore.store.model.Order;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class StoreRepository {

    private static final JsonWriterSettings RELAXED = JsonWriterSettings.builder()
            .outputMode(JsonMode.RELAXED).build();

    private final MongoCollection<Document> collection;
    private final ObjectMapper mapper;

    public StoreRepository(MongoDatabase db, ObjectMapper mapper) {
        this.collection = db.getCollection("orders");
        this.mapper = mapper;
    }

    public void insert(Order order) {
        try {
            collection.insertOne(Document.parse(mapper.writeValueAsString(order)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Order findById(long orderId) {
        Document doc = collection.find(Filters.eq("id", orderId)).first();
        return toEntity(doc);
    }

    public boolean deleteById(long orderId) {
        var result = collection.deleteOne(Filters.eq("id", orderId));
        return result.getDeletedCount() > 0;
    }

    public Map<String, Integer> getInventoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        collection.aggregate(Arrays.asList(
                Aggregates.group("$status", Accumulators.sum("count", 1))
        )).forEach(doc -> counts.put(doc.getString("_id"), doc.getInteger("count")));
        return counts;
    }

    private Order toEntity(Document doc) {
        if (doc == null) return null;
        try {
            doc.remove("_id");
            return mapper.readValue(doc.toJson(RELAXED), Order.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
