-- Development data. Run after database.sql.
BEGIN;

INSERT INTO meal_types VALUES
    ('BREAKFAST', 'Doručak'), ('LUNCH', 'Ručak'), ('DINNER', 'Večera'), ('MAIN', 'Glavna jela'),
    ('APPETIZER', 'Predjela'), ('SALAD', 'Salate'), ('DESSERT', 'Deserti'), ('DRINK', 'Pića') ON CONFLICT (code) DO NOTHING;

INSERT INTO dish_types VALUES
    ('SOUP', 'Supa'), ('STEW', 'Čorba'), ('PASTA', 'Testenina'), ('PIZZA', 'Pica'),
    ('SANDWICH', 'Sendvič'), ('BURGER', 'Burger'), ('RISOTTO', 'Rižoto'), ('MEAT', 'Jelo od mesa'),
    ('FISH', 'Jelo od ribe'), ('VEGETABLE', 'Jelo od povrća'), ('BAKERY', 'Pekarski proizvod'),
    ('CAKE', 'Kolač'), ('LAYER_CAKE', 'Torta'), ('PANCAKES', 'Palačinke') ON CONFLICT (code) DO NOTHING;

INSERT INTO diet_types VALUES
    ('VEGETARIAN', 'Vegetarijanska'), ('VEGAN', 'Veganska'), ('FASTING', 'Posna'),
    ('NON_FASTING', 'Mrsna'), ('CHRONO', 'Hrono'), ('PESCATARIAN', 'Pesketarijanska') ON CONFLICT (code) DO NOTHING;

INSERT INTO preparation_types VALUES
    ('BOIL', 'Kuvanje'), ('BAKE', 'Pečenje'), ('FRY', 'Prženje'), ('SAUTE', 'Dinstanje'),
    ('GRILL', 'Grilovanje'), ('BREAD', 'Pohovanje'), ('STEAM', 'Kuvanje na pari'),
    ('NO_HEAT', 'Bez termičke obrade'), ('OTHER', 'Ostalo') ON CONFLICT (code) DO NOTHING;

INSERT INTO ingredient_categories VALUES
    ('VEGETABLES', 'Povrće'), ('FRUIT', 'Voće'), ('MEAT', 'Meso'), ('FISH', 'Riba'),
    ('DAIRY', 'Mlečni proizvodi'), ('GRAINS', 'Žitarice'), ('SPICES', 'Začini'),
    ('NUTS', 'Orašasti plodovi') ON CONFLICT (code) DO NOTHING;

INSERT INTO measurement_units VALUES
    ('G', 'gram'), ('KG', 'kilogram'), ('ML', 'mililitar'), ('L', 'litar'),
    ('PCS', 'komad'), ('TSP', 'kašičica'), ('TBSP', 'kašika') ON CONFLICT (code) DO NOTHING;

INSERT INTO allergens VALUES
    ('MILK', 'Mleko'), ('GLUTEN', 'Gluten'), ('PEANUT', 'Kikiriki') ON CONFLICT (code) DO NOTHING;

-- Development administrator (password: Admin123).
INSERT INTO app_users (username, email, password_hash, role, activated_at)
VALUES ('admin', 'admin@dishly.com', '$2a$10$yUTGuN5PK3tAMj5.SMIDK.AiDoML9kJFI1kLuVVWGhZBmoSRRuDW2', 'ADMIN', now())
ON CONFLICT DO NOTHING;

INSERT INTO locations (country, region, city, latitude, longitude)
SELECT seed.country, seed.region, seed.city, seed.latitude, seed.longitude
FROM (VALUES
    ('Serbia', 'Belgrade', 'Belgrade', 44.786568, 20.448922),
    ('Serbia', 'Vojvodina', 'Novi Sad', 45.267136, 19.833549),
    ('Serbia', 'Vojvodina', 'Subotica', 46.100376, 19.667587),
    ('Serbia', 'Šumadija and Western Serbia', 'Kragujevac', 44.012794, 20.926773),
    ('Serbia', 'Southern and Eastern Serbia', 'Niš', 43.320902, 21.895759)
) AS seed(country, region, city, latitude, longitude)
WHERE NOT EXISTS (SELECT 1 FROM locations WHERE locations.city = seed.city AND locations.country = seed.country);

-- Main test user (password: user123) for the profile, favorites and ingredient-based recipes.
INSERT INTO app_users (username, email, password_hash, activated_at, location_id, bio)
SELECT 'user', 'user@dishly.com', '$2a$10$1DLTDWMkaj1BvAsMXbY/hOVNPIEBKGmSQgbG34ayAqEme97rij/E6', now(), location.id,
       'Home cook who loves quick weeknight dinners and anything with lemon.'
FROM locations location
WHERE location.city = 'Novi Sad' AND location.country = 'Serbia'
ON CONFLICT DO NOTHING;

-- Supporting authors and reviewers provide distinct ownership, ratings and suggestion authors.
INSERT INTO app_users (username, email, password_hash, activated_at)
VALUES
    ('dishly_demo_author', 'author@dishly.demo.test', '!demo-account!', now()),
    ('dishly_demo_reviewer_1', 'reviewer1@dishly.demo.test', '!demo-account!', now()),
    ('dishly_demo_reviewer_2', 'reviewer2@dishly.demo.test', '!demo-account!', now()),
    ('dishly_demo_reviewer_3', 'reviewer3@dishly.demo.test', '!demo-account!', now())
ON CONFLICT DO NOTHING;

INSERT INTO app_users (username, email, password_hash)
VALUES
    ('demo_ana.petrovic', 'ana.petrovic@dishly.demo.test', '!'),
    ('demo_marko.j', 'marko.j@dishly.demo.test', '!'),
    ('demo_milica.k', 'milica.k@dishly.demo.test', '!')
ON CONFLICT DO NOTHING;

-- Alternate pantry accounts (password: DishlyDemo123!) exercise different matches.
INSERT INTO app_users (username, email, password_hash, activated_at)
VALUES
    ('dishly_pantry_demo', 'pantry@dishly.demo.test', '$2a$12$NBwj0WSpMjtsJ30PTZUkru/dYBMjpPdHPCcphek8Vq1k/8QTAN.eC', now()),
    ('dishly_breakfast_demo', 'breakfast@dishly.demo.test', '$2a$12$NBwj0WSpMjtsJ30PTZUkru/dYBMjpPdHPCcphek8Vq1k/8QTAN.eC', now())
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE demo_recipes (
    title text PRIMARY KEY,
    image text NOT NULL,
    meal_type text NOT NULL,
    dish_type text NOT NULL,
    diet_type text NOT NULL,
    servings integer NOT NULL,
    minutes integer NOT NULL,
    days_ago integer NOT NULL,
    story text NOT NULL,
    ingredient_names text[] NOT NULL,
    ratings smallint[] NOT NULL
) ON COMMIT DROP;

INSERT INTO demo_recipes VALUES
    ('Lemon Chicken & Orzo', 'lemon-chicken-orzo-unranked.png', 'DINNER', 'PASTA', 'NON_FASTING', 2, 30, 4,
     'Golden chicken and tender orzo in a bright lemon sauce, finished with spinach and Parmesan.',
     ARRAY['Boneless chicken breast','Orzo','Chicken stock','Lemon','Garlic','Olive oil','Parmesan','Baby spinach'],
     ARRAY[5,5,5]),
    ('Roasted Pumpkin Soup', 'roasted-pumpkin-soup-unranked.png', 'LUNCH', 'SOUP', 'VEGETARIAN', 4, 35, 11,
     'Roasted pumpkin blended into a creamy soup.',
     ARRAY['Pumpkin','Garlic','Olive oil','Cream'], ARRAY[5,5,4]),
    ('Mediterranean Grain Bowl', 'mediterranean-grain-bowl-unranked.png', 'LUNCH', 'VEGETABLE', 'VEGAN', 2, 25, 6,
     'Quinoa with fresh vegetables, chickpeas and lemon dressing.',
     ARRAY['Quinoa','Chickpeas','Cherry tomatoes','Cucumber','Lemon','Olive oil'], ARRAY[5,4,5]),
    ('Creamy Tomato Pasta', 'creamy-tomato-pasta.png', 'DINNER', 'PASTA', 'NON_FASTING', 2, 20, 1,
     'Pasta tossed with a tomato and cream sauce.',
     ARRAY['Pasta','Cherry tomatoes','Garlic','Cream','Parmesan'], ARRAY[4,5,4]),
    ('Salmon & Avocado Bowl', 'salmon-avocado-bowl.png', 'LUNCH', 'FISH', 'PESCATARIAN', 2, 25, 7,
     'A bowl of quinoa, salmon and sliced avocado.',
     ARRAY['Salmon','Avocado','Quinoa','Lemon'], ARRAY[4,4,5]),
    ('Chipotle Shrimp Tacos', 'chipotle-shrimp-tacos.png', 'DINNER', 'SANDWICH', 'PESCATARIAN', 3, 25, 0,
     'Warm tortillas filled with chipotle shrimp and avocado.',
     ARRAY['Shrimp','Tortillas','Chipotle','Avocado'], ARRAY[5,4,4]),
    ('Spinach & Ricotta Lasagna', 'spinach-ricotta-lasagna.png', 'DINNER', 'PASTA', 'VEGETARIAN', 4, 55, 2,
     'Baked layers of pasta with spinach and ricotta.',
     ARRAY['Lasagna sheets','Baby spinach','Ricotta','Cherry tomatoes'], ARRAY[4,4,4]),
    ('Berry & Yogurt Granola', 'berry-yogurt-granola.png', 'BREAKFAST', 'VEGETABLE', 'VEGETARIAN', 1, 10, 3,
     'Yogurt topped with berries, banana and crunchy granola.',
     ARRAY['Yogurt','Mixed berries','Banana','Granola'], ARRAY[]::smallint[]);

INSERT INTO recipes (
    author_id, title, meal_type_code, dish_type_code, diet_type_code, servings,
    total_minutes, cover_image_path, story, created_at
)
SELECT author.id, demo.title, demo.meal_type, demo.dish_type, demo.diet_type, demo.servings,
       demo.minutes, '/dishly/home/' || demo.image, demo.story,
       now() - make_interval(days => demo.days_ago)
FROM demo_recipes demo
JOIN app_users author ON author.username = CASE
    WHEN demo.title IN ('Lemon Chicken & Orzo', 'Roasted Pumpkin Soup', 'Creamy Tomato Pasta', 'Berry & Yogurt Granola')
        THEN 'user'
    ELSE 'dishly_demo_author'
END
WHERE NOT EXISTS (
    SELECT 1 FROM recipes existing WHERE existing.author_id = author.id AND existing.title = demo.title
);

CREATE TEMP VIEW demo_saved_recipes AS
SELECT recipe.id, demo.*
FROM demo_recipes demo
JOIN recipes recipe ON recipe.title = demo.title
JOIN app_users author ON author.id = recipe.author_id
                     AND author.username IN ('user', 'dishly_demo_author');

INSERT INTO ingredients (name, category_code, default_unit_code)
SELECT seed.name, seed.category, seed.unit
FROM (VALUES
    ('Boneless chicken breast','MEAT','G'), ('Orzo','GRAINS','G'),
    ('Chicken stock','MEAT','ML'), ('Lemon','FRUIT','PCS'), ('Garlic','VEGETABLES','PCS'),
    ('Olive oil','SPICES','ML'), ('Parmesan','DAIRY','G'), ('Baby spinach','VEGETABLES','G'),
    ('Pumpkin','VEGETABLES','G'), ('Cream','DAIRY','ML'), ('Quinoa','GRAINS','G'),
    ('Chickpeas','VEGETABLES','G'), ('Cherry tomatoes','VEGETABLES','G'),
    ('Cucumber','VEGETABLES','PCS'), ('Pasta','GRAINS','G'), ('Salmon','FISH','G'),
    ('Avocado','FRUIT','PCS'), ('Shrimp','FISH','G'), ('Tortillas','GRAINS','PCS'),
    ('Chipotle','SPICES','TSP'), ('Lasagna sheets','GRAINS','G'), ('Ricotta','DAIRY','G'),
    ('Yogurt','DAIRY','G'), ('Mixed berries','FRUIT','G'), ('Banana','FRUIT','PCS'),
    ('Granola','GRAINS','G')
) AS seed(name, category, unit)
WHERE NOT EXISTS (SELECT 1 FROM ingredients WHERE lower(ingredients.name) = lower(seed.name));

INSERT INTO recipe_ingredients (recipe_id, position, ingredient_id, quantity, unit_code)
SELECT recipe.id, item.position, ingredient.id,
       CASE WHEN ingredient.default_unit_code IN ('G', 'ML') THEN 100 ELSE 1 END,
       ingredient.default_unit_code
FROM demo_saved_recipes recipe
CROSS JOIN LATERAL unnest(recipe.ingredient_names) WITH ORDINALITY AS item(name, position)
JOIN LATERAL (
    SELECT id, default_unit_code FROM ingredients WHERE lower(name) = lower(item.name) ORDER BY id LIMIT 1
) ingredient ON true
ON CONFLICT (recipe_id, position) DO NOTHING;

INSERT INTO recipe_steps (recipe_id, position, title, instructions, preparation_type_code, duration_minutes)
SELECT recipe.id, step.position, step.title, step.instructions, step.preparation, step.minutes
FROM demo_saved_recipes recipe
JOIN (VALUES
    ('Lemon Chicken & Orzo', 1, 'Sear the chicken', 'Season and sear the chicken in olive oil until golden. Transfer it to a plate.', 'SAUTE', 8),
    ('Lemon Chicken & Orzo', 2, 'Simmer the orzo', 'Add the garlic, orzo, stock and lemon zest. Simmer until the orzo is tender.', 'BOIL', 12),
    ('Lemon Chicken & Orzo', 3, 'Finish and serve', 'Return the chicken and cook it through. Stir in spinach, Parmesan and lemon juice.', 'SAUTE', 10),
    ('Roasted Pumpkin Soup', 1, 'Roast and blend', 'Roast the pumpkin with garlic and olive oil, then blend with cream.', 'BAKE', 35),
    ('Mediterranean Grain Bowl', 1, 'Assemble the bowl', 'Cook the quinoa, then toss it with chickpeas, diced vegetables, lemon and olive oil.', 'BOIL', 25),
    ('Creamy Tomato Pasta', 1, 'Toss the pasta', 'Cook pasta and toss it with sauteed tomatoes, garlic, cream and Parmesan.', 'BOIL', 20),
    ('Salmon & Avocado Bowl', 1, 'Assemble the bowl', 'Cook the quinoa and salmon. Add avocado and finish with lemon.', 'OTHER', 25),
    ('Chipotle Shrimp Tacos', 1, 'Fill the tacos', 'Cook the shrimp with chipotle and serve in warm tortillas with avocado.', 'SAUTE', 25),
    ('Spinach & Ricotta Lasagna', 1, 'Layer and bake', 'Layer the pasta, ricotta, spinach and tomatoes, then bake until the pasta is tender.', 'BAKE', 55),
    ('Berry & Yogurt Granola', 1, 'Add the toppings', 'Top the yogurt with sliced banana, berries and granola.', 'NO_HEAT', NULL)
) AS step(recipe_title, position, title, instructions, preparation, minutes)
    ON step.recipe_title = recipe.title
ON CONFLICT (recipe_id, position) DO NOTHING;

INSERT INTO recipe_ratings (recipe_id, user_id, stars)
SELECT recipe.id, reviewer.id, rating.stars
FROM demo_saved_recipes recipe
CROSS JOIN LATERAL unnest(recipe.ratings) WITH ORDINALITY AS rating(stars, position)
JOIN app_users reviewer ON reviewer.username = 'dishly_demo_reviewer_' || rating.position
                       AND reviewer.email = 'reviewer' || rating.position || '@dishly.demo.test'
ON CONFLICT (recipe_id, user_id) DO NOTHING;

INSERT INTO favorite_recipes (user_id, recipe_id)
SELECT demo_user.id, recipe.id
FROM demo_saved_recipes recipe
JOIN app_users demo_user ON demo_user.username = 'user'
WHERE recipe.title IN ('Mediterranean Grain Bowl', 'Chipotle Shrimp Tacos', 'Spinach & Ricotta Lasagna')
ON CONFLICT DO NOTHING;

-- The main test user and the alternate pantry account can make two recipes.
-- The breakfast account has a different set for comparison.
INSERT INTO user_ingredients (user_id, ingredient_id)
SELECT DISTINCT pantry_user.id, ingredient.ingredient_id
FROM (VALUES
    ('user', 'Lemon Chicken & Orzo'),
    ('user', 'Mediterranean Grain Bowl'),
    ('dishly_pantry_demo', 'Lemon Chicken & Orzo'),
    ('dishly_pantry_demo', 'Mediterranean Grain Bowl'),
    ('dishly_breakfast_demo', 'Berry & Yogurt Granola')
) AS demo(username, title)
JOIN app_users pantry_user ON pantry_user.username = demo.username
JOIN demo_saved_recipes recipe ON recipe.title = demo.title
JOIN recipe_ingredients ingredient ON ingredient.recipe_id = recipe.id
ON CONFLICT (user_id, ingredient_id) DO NOTHING;

INSERT INTO ingredient_allergens (ingredient_id, allergen_code)
SELECT ingredient.id, seed.allergen
FROM (VALUES
    ('Parmesan', 'MILK'), ('Cream', 'MILK'), ('Ricotta', 'MILK'), ('Yogurt', 'MILK'),
    ('Orzo', 'GLUTEN'), ('Pasta', 'GLUTEN'), ('Lasagna sheets', 'GLUTEN')
) AS seed(name, allergen)
JOIN ingredients ingredient ON ingredient.name = seed.name
ON CONFLICT (ingredient_id, allergen_code) DO NOTHING;

-- Leave pending suggestions for review and provide examples for both reviewed tabs.
INSERT INTO ingredients (name, category_code, default_unit_code)
SELECT demo.name, demo.category, demo.unit
FROM (VALUES
    ('Oat drink', 'DAIRY', 'ML'), ('Chia seeds', 'GRAINS', 'G'),
    ('Shiitake', 'VEGETABLES', 'G'),
    ('Nori', 'VEGETABLES', 'G'),
    ('Kimchi', 'VEGETABLES', 'G'),
    ('Tamarind paste', 'SPICES', 'G'),
    ('Maple syrup', 'SPICES', 'ML'),
    ('Coconut flour', 'GRAINS', 'G'),
    ('Rice vinegar', 'SPICES', 'ML'),
    ('Sun-dried tomatoes', 'VEGETABLES', 'G'),
    ('Tahini', 'SPICES', 'G')
) AS demo(name, category, unit)
WHERE NOT EXISTS (SELECT 1 FROM ingredients WHERE lower(ingredients.name) = lower(demo.name));

INSERT INTO ingredient_category_suggestions (id, ingredient_id, suggested_by, name, explanation, created_at)
SELECT demo.id::uuid, ingredient.id, author.id, demo.name, demo.explanation, now() - demo.age
FROM (VALUES
    ('ce31da0a-5af1-4f98-a108-f7e43589e6d9', 'Oat drink', 'ana.petrovic', 'Plant-based drinks',
     'Plant-based drinks are not dairy products. I suggest a separate category for oat, almond and soy drinks.', interval '1 day'),
    ('197d79c2-f9cb-4e91-a065-4ef3f1c21076', 'Chickpeas', 'marko.j', 'Legumes',
     'Chickpeas, beans and lentils could share a category.', interval '2 days'),
    ('f7b0781f-e97d-44fa-8990-2c153cbb6240', 'Chia seeds', 'milica.k', 'Seeds',
     'A separate category would make chia, flax and sunflower seeds easier to find.', interval '3 days'),
    ('bf599936-2d2f-4c29-ab66-cb39de80e750', 'Shiitake', 'ana.petrovic', 'Mushrooms',
     'A separate category would group shiitake with oyster and button mushrooms.', interval '1 hours'),
    ('f88d5734-ba64-46f0-8b43-de2fbd0da402', 'Nori', 'marko.j', 'Seaweed',
     'Nori and other edible seaweeds would be easier to find together.', interval '2 hours'),
    ('861ddb92-420d-44ea-a5e7-a4ce9bec956e', 'Kimchi', 'milica.k', 'Fermented vegetables',
     'Group kimchi, sauerkraut and other fermented vegetables by preparation.', interval '3 hours'),
    ('be541c09-3562-427d-a84c-3159c8cb5096', 'Tamarind paste', 'ana.petrovic', 'Fruit pastes',
     'Tamarind and date paste could share a category for concentrated fruit ingredients.', interval '4 hours'),
    ('38580826-ee01-4f70-97ba-7dff9ff6a289', 'Maple syrup', 'marko.j', 'Liquid sweeteners',
     'Group maple syrup and similar ingredients used to sweeten recipes.', interval '5 hours'),
    ('67beba69-bcb5-4994-985a-2b1532977a1c', 'Coconut flour', 'milica.k', 'Alternative flours',
     'Coconut and almond flour are commonly used as alternatives to wheat flour.', interval '6 hours'),
    ('891569c5-c5f5-4239-a137-55d698b242d6', 'Rice vinegar', 'ana.petrovic', 'Vinegars',
     'Group rice, apple cider and other vinegars for easier browsing.', interval '7 hours'),
    ('2c6bebb8-a48e-4ad9-a6c8-22a9c814f743', 'Sun-dried tomatoes', 'marko.j', 'Dried vegetables',
     'List dried tomatoes and other dried produce together.', interval '8 hours'),
    ('ad52f87d-b384-4739-8e62-519cebe0c441', 'Tahini', 'milica.k', 'Seed butters',
     'Tahini and sunflower seed butter could share a dedicated category.', interval '9 hours')
) AS demo(id, ingredient, author, name, explanation, age)
JOIN app_users author ON author.email = demo.author || '@dishly.demo.test'
JOIN LATERAL (
    SELECT id FROM ingredients WHERE lower(name) = lower(demo.ingredient) ORDER BY id LIMIT 1
) ingredient ON true
ON CONFLICT (id) DO NOTHING;

INSERT INTO ingredient_categories (code, name)
VALUES ('SEED_SEAWEED', 'Seaweed')
ON CONFLICT (code) DO NOTHING;

UPDATE ingredients
SET category_code = 'SEED_SEAWEED'
WHERE id = (
    SELECT ingredient_id FROM ingredient_category_suggestions
    WHERE id = 'f88d5734-ba64-46f0-8b43-de2fbd0da402' AND status = 'PENDING'
);

UPDATE ingredient_category_suggestions
SET status = 'ACCEPTED', approved_name = 'Seaweed', reviewed_at = created_at + interval '30 minutes'
WHERE id = 'f88d5734-ba64-46f0-8b43-de2fbd0da402' AND status = 'PENDING';

UPDATE ingredient_category_suggestions
SET status = 'REJECTED', reviewed_at = created_at + interval '30 minutes'
WHERE id = '38580826-ee01-4f70-97ba-7dff9ff6a289' AND status = 'PENDING';

DROP VIEW demo_saved_recipes;
COMMIT;
