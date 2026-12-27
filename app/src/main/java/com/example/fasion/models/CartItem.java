package com.example.fasion.models;

public class CartItem {

    private int cartItemId;
    private int productId;
    private String name;
    private double price;
    private int quantity;
    private int imageResource;

    public CartItem(int cartItemId, int productId, String name,
                    double price, int quantity, int imageResource) {
        this.cartItemId = cartItemId;
        this.productId = productId;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.imageResource = imageResource;
    }

    public int getCartItemId() {
        return cartItemId;
    }

    public int getProductId() {
        return productId;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getImageResource() {
        return imageResource;
    }
}