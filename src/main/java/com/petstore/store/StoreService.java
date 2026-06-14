package com.petstore.store;

import com.petstore.store.model.Order;
import io.javalin.http.NotFoundResponse;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class StoreService {

    private final StoreRepository repo;

    public StoreService(StoreRepository repo) {
        this.repo = repo;
    }

    public Order placeOrder(Order order) {
        if (order.getId() == null) {
            order.setId(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
        }
        repo.insert(order);
        return order;
    }

    public Order getOrderById(long orderId) {
        Order order = repo.findById(orderId);
        if (order == null) throw new NotFoundResponse("Order not found");
        return order;
    }

    public void deleteOrder(long orderId) {
        if (!repo.deleteById(orderId)) {
            throw new NotFoundResponse("Order not found");
        }
    }

    public Map<String, Integer> getInventory() {
        return repo.getInventoryCounts();
    }
}
