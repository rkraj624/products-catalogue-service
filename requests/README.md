# IntelliJ endpoint testing

1. Start `ProductsApplication` from IntelliJ.
2. Open `requests/catalog.http`.
3. Select the `local` environment in the **Run with** menu.
4. Execute the requests in order using the green gutter icon.

`http-client.private.env.json` holds local credentials and is ignored by Git. Update it to match `INITIAL_ADMIN_EMAIL`, `INITIAL_ADMIN_PASSWORD`, or any administrator account you created.

The requests include response assertions and store the generated user and product IDs for later requests. Configure `READ_DB_*` first: authenticated catalogue GET requests use the read replica.

For terminal testing, see `catalog-curl.sh`. It contains a cURL command for every API endpoint; set the variables at its top and run individual commands. The file includes destructive delete examples, so it is intentionally a reference rather than an automated script.

For Postman, import `products.postman_collection.json` using **Import > File**. Run the requests in their numbered order. The collection automatically creates unique values and captures the generated IDs; the last two requests delete the test product and user.

To seed products through the API, run `./requests/seed-products.sh 1000` while the application is running. Pass a larger count such as `2500` for more products. The script uses `SEEDED-000001`-style unique SKUs and stops if any request does not return `201`.
