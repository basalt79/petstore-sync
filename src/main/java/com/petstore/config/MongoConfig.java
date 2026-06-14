package com.petstore.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;

public class MongoConfig {

    private final MongoClient client;
    private final MongoDatabase database;

    public MongoConfig(String uri) {
        this.client = MongoClients.create(uri);
        this.database = client.getDatabase("petstore");
        createIndexes();
    }

    private void createIndexes() {
        database.getCollection("pets").createIndex(
                Indexes.ascending("id"), new IndexOptions().unique(true));
        database.getCollection("pets").createIndex(Indexes.ascending("status"));
        database.getCollection("pets").createIndex(Indexes.ascending("tags.name"));

        database.getCollection("orders").createIndex(
                Indexes.ascending("id"), new IndexOptions().unique(true));

        database.getCollection("users").createIndex(
                Indexes.ascending("username"), new IndexOptions().unique(true));
        database.getCollection("users").createIndex(Indexes.ascending("id"));
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    public void close() {
        client.close();
    }
}
