#!/usr/bin/env bash
# cURL reference for the product catalogue API.
#
# Copy individual commands into Postman (Import > Raw text) or a terminal.
# Do not run this file as a whole: it includes destructive DELETE examples.
#
# `admin@example.com` / `change-me-please` are the local initial-admin values.
# The UUIDs below are literal example values. After registering a user or
# creating a product, replace them with the `id` from that response.

# -----------------------------------------------------------------------------
# Users
# -----------------------------------------------------------------------------

# Register a user. Every newly registered user receives the USER role.
curl -i -sS -X POST "http://localhost:8080/api/users" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Jane Doe",
    "email": "jane@example.com",
    "password": "change-me-please"
  }'

# List all users (ADMIN only).
curl -i -sS -u "admin@example.com:change-me-please" \
  "http://localhost:8080/api/users"

# Get one user (ADMIN only).
curl -i -sS -u "admin@example.com:change-me-please" \
  "http://localhost:8080/api/users/11111111-1111-1111-1111-111111111111"

# Update a user's name and email (ADMIN only).
curl -i -sS -X PUT "http://localhost:8080/api/users/11111111-1111-1111-1111-111111111111" \
  -u "admin@example.com:change-me-please" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Jane Smith",
    "email": "jane.smith@example.com"
  }'

# Promote or demote a user (ADMIN only). Valid roles: USER, ADMIN.
curl -i -sS -X PATCH "http://localhost:8080/api/users/11111111-1111-1111-1111-111111111111/role" \
  -u "admin@example.com:change-me-please" \
  -H "Content-Type: application/json" \
  -d '{"role":"ADMIN"}'

# Delete a user (ADMIN only; destructive).
curl -i -sS -X DELETE \
  -u "admin@example.com:change-me-please" \
  "http://localhost:8080/api/users/11111111-1111-1111-1111-111111111111"

# -----------------------------------------------------------------------------
# Products
# -----------------------------------------------------------------------------

# List products (authenticated USER or ADMIN; routed to the read replica).
curl -i -sS -u "jane@example.com:change-me-please" \
  "http://localhost:8080/api/products"

# Get one product (authenticated USER or ADMIN; routed to the read replica).
curl -i -sS -u "jane@example.com:change-me-please" \
  "http://localhost:8080/api/products/22222222-2222-2222-2222-222222222222"

# Create a product (ADMIN only; routed to the primary database).
curl -i -sS -X POST "http://localhost:8080/api/products" \
  -u "admin@example.com:change-me-please" \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "HEADPHONES-001",
    "name": "Wireless Headphones",
    "description": "Noise-cancelling headphones",
    "price": 99.99,
    "active": true
  }'

# Update a product (ADMIN only; routed to the primary database).
curl -i -sS -X PUT "http://localhost:8080/api/products/22222222-2222-2222-2222-222222222222" \
  -u "admin@example.com:change-me-please" \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "HEADPHONES-001",
    "name": "Wireless Headphones Pro",
    "description": "Updated noise-cancelling headphones",
    "price": 129.99,
    "active": true
  }'

# Delete a product (ADMIN only; destructive).
curl -i -sS -X DELETE \
  -u "admin@example.com:change-me-please" \
  "http://localhost:8080/api/products/22222222-2222-2222-2222-222222222222"
