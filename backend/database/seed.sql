-- Development and test data for every feature. Run after database.sql.
-- Safe to run again: it only adds missing rows and never deletes or overwrites existing data.
-- Logins: admin@dishly.com / Admin123, user@dishly.com / user123,
-- pantry@dishly.demo.test and breakfast@dishly.demo.test / DishlyDemo123!
SET client_encoding = 'UTF8';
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
-- Some of the main user's items have details. The chicken expires in exactly 7 days,
-- so the expiry reminder is created right after the backend starts.
INSERT INTO user_ingredients (user_id, ingredient_id, brand, quantity, unit_code, expires_on)
SELECT pantry.user_id, pantry.ingredient_id, details.brand, details.quantity, details.unit,
       CURRENT_DATE + details.days_left
FROM (
    SELECT DISTINCT pantry_user.id AS user_id, pantry_user.username, ingredient.ingredient_id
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
) pantry
JOIN ingredients ingredient ON ingredient.id = pantry.ingredient_id
LEFT JOIN (VALUES
    ('Boneless chicken breast', 'Carnex', 500, 'G', 7),
    ('Baby spinach', NULL, 150, 'G', 2),
    ('Parmesan', 'Parmigiano Reggiano', 200, 'G', 30),
    ('Chicken stock', NULL, 1, 'L', 14),
    ('Olive oil', 'Monini', 750, 'ML', NULL)
) AS details(name, brand, quantity, unit, days_left)
    ON pantry.username = 'user' AND details.name = ingredient.name
ON CONFLICT (user_id, ingredient_id) DO NOTHING;

-- Populate only newly created demo lists so rerunning the seed preserves edited items.
WITH new_lists AS (
    INSERT INTO shopping_lists (user_id, name, permanent, planned_date)
    SELECT u.id, demo.name, demo.permanent, demo.planned_date
    FROM app_users u
    CROSS JOIN (VALUES
        ('Weekly groceries', false, current_date + 1),
        ('Kitchen staples', true, NULL)
    ) AS demo(name, permanent, planned_date)
    WHERE u.email = 'user@dishly.com'
      AND NOT EXISTS (SELECT 1 FROM shopping_lists l WHERE l.user_id = u.id AND l.name = demo.name)
    RETURNING id, name
)
INSERT INTO shopping_list_items (list_id, ingredient_id, quantity, unit_code, purchased)
SELECT l.id, i.id, demo.quantity, demo.unit, demo.purchased
FROM (VALUES
    ('Weekly groceries', 'Baby spinach', 150, 'G', true),
    ('Weekly groceries', 'Parmesan', 200, 'G', false),
    ('Weekly groceries', 'Boneless chicken breast', 500, 'G', false),
    ('Kitchen staples', 'Olive oil', 1, 'L', false),
    ('Kitchen staples', 'Pasta', 500, 'G', false)
) AS demo(list_name, ingredient, quantity, unit, purchased)
JOIN new_lists l ON l.name = demo.list_name
JOIN ingredients i ON i.name = demo.ingredient AND i.brand IS NULL;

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

-- Content reports in every state for the reporter list and the admin moderation queue.
-- The main user reports demo recipes, and the pantry account reports the main user's recipes.
CREATE TEMP TABLE demo_reports (
    reporter text NOT NULL,
    recipe_title text NOT NULL,
    kind text NOT NULL,
    reason text PRIMARY KEY,
    status text NOT NULL,
    hours_ago integer NOT NULL,
    rejection_reason text,
    correction text
) ON COMMIT DROP;

INSERT INTO demo_reports VALUES
    ('user', 'Salmon & Avocado Bowl', 'RECIPE', 'The steps do not say how long to cook the salmon.', 'NEW', 2, NULL, NULL),
    ('user', 'Chipotle Shrimp Tacos', 'PHOTO', 'The photo does not show the finished tacos.', 'NEW', 26, NULL, NULL),
    ('user', 'Spinach & Ricotta Lasagna', 'RECIPE', 'The recipe looks copied from another website.', 'REJECTED', 72, 'We could not find a matching recipe elsewhere.', NULL),
    ('user', 'Mediterranean Grain Bowl', 'RECIPE', 'The ingredient amounts are unrealistic.', 'ACCEPTED', 96, NULL,
     'Use realistic amounts for two servings.'),
    ('user', 'Spinach & Ricotta Lasagna', 'PHOTO', 'The cover photo is blurry.', 'WITHDRAWN', 120, NULL, NULL),
    ('dishly_pantry_demo', 'Creamy Tomato Pasta', 'RECIPE', 'The sauce step is missing the cooking time.', 'NEW', 3, NULL, NULL),
    ('dishly_pantry_demo', 'Roasted Pumpkin Soup', 'PHOTO', 'The cover photo shows a different soup.', 'ACCEPTED', 48, NULL,
     'Upload a photo of the roasted pumpkin soup.');

INSERT INTO content_reports (
    reporter_id, recipe_id, target_title, target_type, target_ref, reason, created_at,
    status, decided_at, decided_by, rejection_reason
)
SELECT reporter.id, recipe.id, recipe.title, demo.kind,
       CASE demo.kind WHEN 'RECIPE' THEN recipe.id::text ELSE recipe.cover_image_path END,
       demo.reason, now() - make_interval(hours => demo.hours_ago), demo.status,
       CASE WHEN demo.status IN ('ACCEPTED', 'REJECTED') THEN now() - make_interval(hours => demo.hours_ago - 1) END,
       CASE WHEN demo.status IN ('ACCEPTED', 'REJECTED') THEN admin.id END,
       demo.rejection_reason
FROM demo_reports demo
JOIN app_users reporter ON reporter.username = demo.reporter
JOIN demo_saved_recipes saved ON saved.title = demo.recipe_title
JOIN recipes recipe ON recipe.id = saved.id
JOIN app_users admin ON admin.username = 'admin'
WHERE NOT EXISTS (
    SELECT 1 FROM content_reports existing
    WHERE existing.reporter_id = reporter.id AND existing.recipe_id = recipe.id AND existing.reason = demo.reason
);

-- Notifications match the messages the backend creates for the same events.
INSERT INTO notifications (recipient_id, type, message, link, created_at, is_read)
SELECT notice.recipient_id, notice.type, notice.message, notice.link, notice.created_at, notice.is_read
FROM (
    SELECT admin.id AS recipient_id, 'NEW_REPORT' AS type,
           'New ' || CASE report.target_type WHEN 'PHOTO' THEN 'recipe photo' ELSE 'recipe' END
               || ' report for “' || report.target_title || '”.' AS message,
           '/admin?report=' || report.id AS link, report.created_at, report.status <> 'NEW' AS is_read
    FROM content_reports report
    JOIN demo_reports demo ON demo.reason = report.reason AND demo.status = report.status
    JOIN app_users admin ON admin.role = 'ADMIN'
    UNION ALL
    SELECT report.reporter_id, 'REPORT_DECISION',
           'Your report for “' || report.target_title || '” was '
               || CASE report.status WHEN 'REJECTED' THEN 'rejected. Reason: ' || report.rejection_reason
                                     ELSE 'accepted.' END,
           '/profile?tab=reports&report=' || report.id, report.decided_at, report.status = 'REJECTED'
    FROM content_reports report
    JOIN demo_reports demo ON demo.reason = report.reason AND demo.status = report.status
    WHERE report.status IN ('ACCEPTED', 'REJECTED')
    UNION ALL
    SELECT recipe.author_id, 'CONTENT_CORRECTION',
           'Please update ' || CASE report.target_type WHEN 'PHOTO' THEN 'the photo in your recipe “'
                                                       ELSE 'your recipe “' END
               || report.target_title || '”. ' || demo.correction,
           '/recipes/' || report.recipe_id || '/edit', report.decided_at, false
    FROM content_reports report
    JOIN demo_reports demo ON demo.reason = report.reason AND demo.status = report.status
    JOIN recipes recipe ON recipe.id = report.recipe_id
    WHERE report.status = 'ACCEPTED' AND demo.correction IS NOT NULL
    UNION ALL
    SELECT admin.id, 'CATEGORY_SUGGESTION', 'New category suggestion: ' || suggestion.name,
           '/admin?suggestion=' || suggestion.id, suggestion.created_at, suggestion.status <> 'PENDING'
    FROM ingredient_category_suggestions suggestion
    JOIN app_users author ON author.id = suggestion.suggested_by AND author.email LIKE '%@dishly.demo.test'
    JOIN app_users admin ON admin.role = 'ADMIN'
    UNION ALL
    SELECT suggestion.suggested_by, 'CATEGORY_DECISION',
           'Your category suggestion "' || suggestion.name || '" was '
               || CASE WHEN suggestion.status = 'ACCEPTED' THEN 'approved as "' || suggestion.approved_name || '".'
                       ELSE 'rejected.' END,
           NULL, suggestion.reviewed_at, false
    FROM ingredient_category_suggestions suggestion
    JOIN app_users author ON author.id = suggestion.suggested_by AND author.email LIKE '%@dishly.demo.test'
    WHERE suggestion.status <> 'PENDING'
) notice
WHERE NOT EXISTS (
    SELECT 1 FROM notifications existing
    WHERE existing.recipient_id = notice.recipient_id AND existing.type = notice.type
      AND existing.message = notice.message AND existing.link IS NOT DISTINCT FROM notice.link
);

DROP VIEW demo_saved_recipes;

-- World map recipes: fictional variations with approximate city centers, not claims
-- about a dish's historical origin. Only new map recipes get ingredients and steps.
CREATE TEMP TABLE world_menu (
    id integer PRIMARY KEY,
    city text NOT NULL,
    country text NOT NULL,
    latitude numeric NOT NULL,
    longitude numeric NOT NULL,
    base text NOT NULL,
    title text UNIQUE NOT NULL,
    seasoning text NOT NULL,
    extra text NOT NULL,
    region text,
    author_place_id integer
) ON COMMIT DROP;

INSERT INTO world_menu (id, city, country, latitude, longitude, base, title, seasoning, extra) VALUES
    (1, 'Anchorage', 'United States', 61.218, -149.900, 'salmon', 'Dill & Radish Salmon Bowl', 'Dill', 'Radish'),
    (2, 'Vancouver', 'Canada', 49.283, -123.121, 'salmon', 'Ginger Salmon with Nori', 'Ginger', 'Nori'),
    (3, 'Calgary', 'Canada', 51.045, -114.072, 'soup', 'Smoky Pumpkin & Corn Soup', 'Smoked paprika', 'Sweet corn'),
    (4, 'Toronto', 'Canada', 43.653, -79.383, 'granola', 'Maple Apple Crunch', 'Cinnamon', 'Apple'),
    (5, 'Montreal', 'Canada', 45.502, -73.567, 'lasagna', 'Thyme & Mushroom Lasagna', 'Thyme', 'Mushrooms'),
    (6, 'Halifax', 'Canada', 44.649, -63.575, 'tacos', 'Lemon Dill Shrimp Tacos', 'Dill', 'Cucumber'),
    (7, 'Seattle', 'United States', 47.606, -122.332, 'pasta', 'Rosemary Mushroom Pasta', 'Rosemary', 'Mushrooms'),
    (8, 'San Francisco', 'United States', 37.775, -122.419, 'bowl', 'Basil & Avocado Quinoa', 'Basil', 'Avocado'),
    (9, 'Los Angeles', 'United States', 34.052, -118.244, 'tacos', 'Mango Chili Shrimp Tacos', 'Chili flakes', 'Mango'),
    (10, 'Honolulu', 'United States', 21.307, -157.858, 'salmon', 'Pineapple Ginger Salmon', 'Ginger', 'Pineapple'),
    (11, 'Denver', 'United States', 39.739, -104.990, 'chicken', 'Smoked Paprika Chicken Orzo', 'Smoked paprika', 'Bell pepper'),
    (12, 'Chicago', 'United States', 41.878, -87.630, 'lasagna', 'Oregano & Pepper Lasagna', 'Oregano', 'Bell pepper'),
    (13, 'New York', 'United States', 40.713, -74.006, 'pasta', 'Chili Tomato Pasta with Olives', 'Chili flakes', 'Olives'),
    (14, 'New Orleans', 'United States', 29.951, -90.072, 'tacos', 'Smoky Shrimp & Corn Tacos', 'Smoked paprika', 'Sweet corn'),
    (15, 'Miami', 'United States', 25.762, -80.192, 'bowl', 'Cilantro Mango Grain Bowl', 'Cilantro', 'Mango'),
    (16, 'Mexico City', 'Mexico', 19.433, -99.133, 'tacos', 'Cumin Shrimp & Avocado Tacos', 'Cumin', 'Avocado'),
    (17, 'Guatemala City', 'Guatemala', 14.635, -90.507, 'soup', 'Pumpkin Soup with Cumin & Corn', 'Cumin', 'Sweet corn'),
    (18, 'San José', 'Costa Rica', 9.928, -84.091, 'granola', 'Pineapple Cinnamon Granola', 'Cinnamon', 'Pineapple'),
    (19, 'Havana', 'Cuba', 23.113, -82.367, 'chicken', 'Oregano Chicken with Black Beans', 'Oregano', 'Black beans'),
    (20, 'Kingston', 'Jamaica', 17.972, -76.793, 'chicken', 'Allspice Chicken & Mango Orzo', 'Allspice', 'Mango'),
    (21, 'Bogotá', 'Colombia', 4.711, -74.072, 'soup', 'Cilantro Pumpkin Soup with Beans', 'Cilantro', 'Black beans'),
    (22, 'Quito', 'Ecuador', -0.181, -78.468, 'bowl', 'Andean Corn & Quinoa Salad', 'Cilantro', 'Sweet corn'),
    (23, 'Lima', 'Peru', -12.046, -77.043, 'salmon', 'Cilantro Salmon & Mango Bowl', 'Cilantro', 'Mango'),
    (24, 'La Paz', 'Bolivia', -16.500, -68.150, 'bowl', 'Cumin Beet Quinoa Bowl', 'Cumin', 'Beetroot'),
    (25, 'Santiago', 'Chile', -33.449, -70.669, 'salmon', 'Smoked Paprika Salmon & Peppers', 'Smoked paprika', 'Bell pepper'),
    (26, 'Buenos Aires', 'Argentina', -34.604, -58.382, 'pasta', 'Parsley & Roasted Pepper Pasta', 'Parsley', 'Bell pepper'),
    (27, 'Montevideo', 'Uruguay', -34.901, -56.164, 'lasagna', 'Pumpkin & Nutmeg Lasagna', 'Nutmeg', 'Pumpkin'),
    (28, 'São Paulo', 'Brazil', -23.551, -46.633, 'pasta', 'Basil Tomato Pasta with Corn', 'Basil', 'Sweet corn'),
    (29, 'Rio de Janeiro', 'Brazil', -22.907, -43.173, 'tacos', 'Pineapple & Cilantro Shrimp Tacos', 'Cilantro', 'Pineapple'),
    (30, 'Manaus', 'Brazil', -3.119, -60.022, 'granola', 'Mango & Ginger Yogurt Crunch', 'Ginger', 'Mango'),
    (31, 'Reykjavík', 'Iceland', 64.147, -21.942, 'granola', 'Cardamom Berry Yogurt', 'Cardamom', 'Apple'),
    (32, 'Dublin', 'Ireland', 53.350, -6.260, 'soup', 'Thyme Pumpkin & Leek Soup', 'Thyme', 'Leek'),
    (33, 'London', 'United Kingdom', 51.507, -0.128, 'chicken', 'Tarragon Chicken & Pea Orzo', 'Tarragon', 'Peas'),
    (34, 'Lisbon', 'Portugal', 38.722, -9.139, 'salmon', 'Parsley Salmon with Olives', 'Parsley', 'Olives'),
    (35, 'Madrid', 'Spain', 40.417, -3.704, 'pasta', 'Smoked Paprika Tomato Pasta', 'Smoked paprika', 'Olives'),
    (36, 'Paris', 'France', 48.857, 2.352, 'lasagna', 'Tarragon Leek Lasagna', 'Tarragon', 'Leek'),
    (37, 'Amsterdam', 'Netherlands', 52.368, 4.904, 'granola', 'Spiced Pear & Berry Granola', 'Cinnamon', 'Pear'),
    (38, 'Berlin', 'Germany', 52.520, 13.405, 'soup', 'Pumpkin & Carrot Soup with Nutmeg', 'Nutmeg', 'Carrot'),
    (39, 'Oslo', 'Norway', 59.914, 10.752, 'salmon', 'Dill Salmon & Cucumber Bowl', 'Dill', 'Cucumber'),
    (40, 'Helsinki', 'Finland', 60.170, 24.938, 'granola', 'Cardamom Pear Breakfast Bowl', 'Cardamom', 'Pear'),
    (41, 'Warsaw', 'Poland', 52.230, 21.012, 'bowl', 'Dill & Beetroot Grain Salad', 'Dill', 'Beetroot'),
    (42, 'Prague', 'Czechia', 50.076, 14.438, 'chicken', 'Caraway Chicken & Mushroom Orzo', 'Caraway', 'Mushrooms'),
    (43, 'Vienna', 'Austria', 48.208, 16.374, 'granola', 'Vanilla Apricot Granola', 'Vanilla', 'Apricot'),
    (44, 'Rome', 'Italy', 41.903, 12.496, 'pasta', 'Basil Tomato Pasta with Zucchini', 'Basil', 'Zucchini'),
    (45, 'Naples', 'Italy', 40.852, 14.268, 'lasagna', 'Basil & Eggplant Lasagna', 'Basil', 'Eggplant'),
    (46, 'Zagreb', 'Croatia', 45.815, 15.982, 'pasta', 'Thyme & Leek Tomato Pasta', 'Thyme', 'Leek'),
    (47, 'Belgrade', 'Serbia', 44.786568, 20.448922, 'chicken', 'Paprika Chicken & Pea Orzo', 'Paprika', 'Peas'),
    (48, 'Athens', 'Greece', 37.984, 23.728, 'bowl', 'Oregano Olive Grain Salad', 'Oregano', 'Olives'),
    (49, 'Kyiv', 'Ukraine', 50.450, 30.523, 'soup', 'Dill Pumpkin & Beet Soup', 'Dill', 'Beetroot'),
    (50, 'Istanbul', 'Türkiye', 41.008, 28.978, 'bowl', 'Mint & Pomegranate Quinoa', 'Mint', 'Pomegranate'),
    (51, 'Casablanca', 'Morocco', 33.573, -7.590, 'chicken', 'Cumin Chicken & Apricot Orzo', 'Cumin', 'Apricot'),
    (52, 'Tunis', 'Tunisia', 36.806, 10.182, 'pasta', 'Chili Tomato Pasta with Chickpeas', 'Chili flakes', 'Chickpeas'),
    (53, 'Cairo', 'Egypt', 30.044, 31.236, 'soup', 'Cumin Pumpkin & Carrot Soup', 'Cumin', 'Carrot'),
    (54, 'Dakar', 'Senegal', 14.717, -17.467, 'salmon', 'Chili Salmon with Mango', 'Chili flakes', 'Mango'),
    (55, 'Accra', 'Ghana', 5.604, -0.187, 'tacos', 'Ginger Shrimp & Pineapple Tacos', 'Ginger', 'Pineapple'),
    (56, 'Lagos', 'Nigeria', 6.524, 3.379, 'chicken', 'Thyme Chicken with Sweet Peppers', 'Thyme', 'Bell pepper'),
    (57, 'Addis Ababa', 'Ethiopia', 9.030, 38.740, 'soup', 'Turmeric Pumpkin & Lentil Soup', 'Turmeric', 'Lentils'),
    (58, 'Nairobi', 'Kenya', -1.292, 36.822, 'bowl', 'Ginger Quinoa with Carrot', 'Ginger', 'Carrot'),
    (59, 'Dar es Salaam', 'Tanzania', -6.792, 39.208, 'granola', 'Cardamom Mango Granola', 'Cardamom', 'Mango'),
    (60, 'Kigali', 'Rwanda', -1.944, 30.062, 'bowl', 'Paprika & Black Bean Quinoa', 'Paprika', 'Black beans'),
    (61, 'Luanda', 'Angola', -8.839, 13.290, 'tacos', 'Paprika Shrimp & Pepper Tacos', 'Paprika', 'Bell pepper'),
    (62, 'Windhoek', 'Namibia', -22.560, 17.066, 'soup', 'Smoked Pumpkin & Lentil Soup', 'Smoked paprika', 'Lentils'),
    (63, 'Johannesburg', 'South Africa', -26.204, 28.047, 'lasagna', 'Spinach & Sweet Corn Lasagna', 'Paprika', 'Sweet corn'),
    (64, 'Cape Town', 'South Africa', -33.925, 18.424, 'salmon', 'Turmeric Salmon with Peas', 'Turmeric', 'Peas'),
    (65, 'Antananarivo', 'Madagascar', -18.879, 47.508, 'granola', 'Vanilla Pineapple Crunch', 'Vanilla', 'Pineapple'),
    (66, 'Beirut', 'Lebanon', 33.894, 35.502, 'bowl', 'Parsley & Pomegranate Grain Salad', 'Parsley', 'Pomegranate'),
    (67, 'Amman', 'Jordan', 31.954, 35.911, 'chicken', 'Sumac Chicken & Olive Orzo', 'Sumac', 'Olives'),
    (68, 'Riyadh', 'Saudi Arabia', 24.714, 46.675, 'granola', 'Cardamom & Date Granola', 'Cardamom', 'Dates'),
    (69, 'Dubai', 'United Arab Emirates', 25.205, 55.271, 'bowl', 'Sumac Quinoa with Dates', 'Sumac', 'Dates'),
    (70, 'Muscat', 'Oman', 23.589, 58.406, 'tacos', 'Turmeric Shrimp & Mango Tacos', 'Turmeric', 'Mango'),
    (71, 'Tehran', 'Iran', 35.689, 51.389, 'chicken', 'Turmeric Chicken with Apricots', 'Turmeric', 'Apricot'),
    (72, 'Tbilisi', 'Georgia', 41.715, 44.827, 'lasagna', 'Cilantro Spinach & Eggplant Bake', 'Cilantro', 'Eggplant'),
    (73, 'Tashkent', 'Uzbekistan', 41.299, 69.240, 'chicken', 'Cumin Chicken & Carrot Orzo', 'Cumin', 'Carrot'),
    (74, 'Almaty', 'Kazakhstan', 43.222, 76.851, 'granola', 'Ginger Apple Yogurt Bowl', 'Ginger', 'Apple'),
    (75, 'Karachi', 'Pakistan', 24.861, 67.010, 'soup', 'Ginger Pumpkin & Lentil Soup', 'Ginger', 'Lentils'),
    (76, 'New Delhi', 'India', 28.614, 77.209, 'bowl', 'Garam Masala Quinoa with Peas', 'Garam masala', 'Peas'),
    (77, 'Mumbai', 'India', 19.076, 72.878, 'chicken', 'Masala Chicken & Tomato Orzo', 'Garam masala', 'Cherry tomatoes'),
    (78, 'Kathmandu', 'Nepal', 27.717, 85.324, 'soup', 'Coriander Pumpkin & Lentil Soup', 'Coriander', 'Lentils'),
    (79, 'Dhaka', 'Bangladesh', 23.810, 90.413, 'salmon', 'Turmeric Salmon & Cucumber Bowl', 'Turmeric', 'Cucumber'),
    (80, 'Colombo', 'Sri Lanka', 6.927, 79.861, 'tacos', 'Chili Shrimp & Pineapple Tacos', 'Chili flakes', 'Pineapple'),
    (81, 'Ulaanbaatar', 'Mongolia', 47.886, 106.906, 'soup', 'Caraway Pumpkin & Leek Soup', 'Caraway', 'Leek'),
    (82, 'Beijing', 'China', 39.904, 116.407, 'chicken', 'Ginger Chicken & Shiitake Orzo', 'Ginger', 'Shiitake'),
    (83, 'Shanghai', 'China', 31.230, 121.474, 'pasta', 'Chili Shiitake Tomato Pasta', 'Chili flakes', 'Shiitake'),
    (84, 'Hong Kong', 'China', 22.319, 114.169, 'tacos', 'Ginger Shrimp & Cucumber Tacos', 'Ginger', 'Cucumber'),
    (85, 'Seoul', 'South Korea', 37.567, 126.978, 'salmon', 'Chili Salmon & Kimchi Bowl', 'Chili flakes', 'Kimchi'),
    (86, 'Tokyo', 'Japan', 35.676, 139.650, 'salmon', 'Wasabi Salmon with Nori', 'Wasabi', 'Nori'),
    (87, 'Taipei', 'Taiwan', 25.034, 121.565, 'granola', 'Ginger Pear Yogurt Crunch', 'Ginger', 'Pear'),
    (88, 'Hanoi', 'Vietnam', 21.028, 105.834, 'bowl', 'Mint & Carrot Quinoa Salad', 'Mint', 'Carrot'),
    (89, 'Bangkok', 'Thailand', 13.756, 100.502, 'soup', 'Ginger Pumpkin & Corn Soup', 'Ginger', 'Sweet corn'),
    (90, 'Manila', 'Philippines', 14.600, 120.984, 'tacos', 'Basil Mango Shrimp Tacos', 'Basil', 'Mango'),
    (91, 'Singapore', 'Singapore', 1.352, 103.820, 'pasta', 'Chili Garlic Tomato Pasta', 'Chili flakes', 'Zucchini'),
    (92, 'Jakarta', 'Indonesia', -6.209, 106.846, 'bowl', 'Turmeric & Pineapple Quinoa', 'Turmeric', 'Pineapple'),
    (93, 'Perth', 'Australia', -31.951, 115.861, 'lasagna', 'Rosemary Pumpkin Lasagna', 'Rosemary', 'Pumpkin'),
    (94, 'Darwin', 'Australia', -12.463, 130.846, 'tacos', 'Cilantro Shrimp & Avocado Tacos', 'Cilantro', 'Avocado'),
    (95, 'Melbourne', 'Australia', -37.814, 144.963, 'granola', 'Vanilla Berry & Pear Granola', 'Vanilla', 'Pear'),
    (96, 'Sydney', 'Australia', -33.869, 151.209, 'salmon', 'Basil Salmon with Cherry Tomatoes', 'Basil', 'Cherry tomatoes'),
    (97, 'Auckland', 'New Zealand', -36.849, 174.763, 'granola', 'Mint Kiwi Breakfast Bowl', 'Mint', 'Kiwi'),
    (98, 'Christchurch', 'New Zealand', -43.533, 172.637, 'lasagna', 'Thyme Spinach & Zucchini Bake', 'Thyme', 'Zucchini'),
    (99, 'Suva', 'Fiji', -18.142, 178.442, 'tacos', 'Mint Pineapple Shrimp Tacos', 'Mint', 'Pineapple'),
    (100, 'Papeete', 'French Polynesia', -17.552, -149.559, 'salmon', 'Mint Mango Salmon Bowl', 'Mint', 'Mango');

-- Keep the original demo authors at their existing locations.
UPDATE world_menu SET author_place_id = 1 + (id + 22) % 100;

-- Three recipes per city, two cities per region. Each regional cook publishes
-- recipes from a different city so both map sources exercise the hierarchy.
WITH cities (city_id, city, region, country, latitude, longitude, author_city) AS (VALUES
    (1, 'Novi Sad', 'Vojvodina', 'Serbia', 45.267136, 19.833549, 7),
    (2, 'Subotica', 'Vojvodina', 'Serbia', 46.100376, 19.667587, 8),
    (3, 'Kragujevac', 'Šumadija and Western Serbia', 'Serbia', 44.012794, 20.926773, 9),
    (4, 'Užice', 'Šumadija and Western Serbia', 'Serbia', 43.855, 19.843, 10),
    (5, 'Niš', 'Southern and Eastern Serbia', 'Serbia', 43.320902, 21.895759, 11),
    (6, 'Pirot', 'Southern and Eastern Serbia', 'Serbia', 43.153, 22.587, 12),
    (7, 'Palermo', 'Sicily', 'Italy', 38.116, 13.362, 1),
    (8, 'Catania', 'Sicily', 'Italy', 37.508, 15.083, 2),
    (9, 'Florence', 'Tuscany', 'Italy', 43.770, 11.255, 3),
    (10, 'Pisa', 'Tuscany', 'Italy', 43.716, 10.402, 4),
    (11, 'Milan', 'Lombardy', 'Italy', 45.464, 9.190, 5),
    (12, 'Bergamo', 'Lombardy', 'Italy', 45.698, 9.677, 6)
), dishes (id, city_id, base, title, seasoning, extra) AS (VALUES
    (101, 1, 'chicken', 'Danube Paprika Chicken Orzo', 'Paprika', 'Bell pepper'),
    (102, 1, 'soup', 'Pumpkin Soup with Dill & Peas', 'Dill', 'Peas'),
    (103, 1, 'granola', 'Novi Sad Apricot Crunch', 'Cinnamon', 'Apricot'),
    (104, 2, 'lasagna', 'Spinach & Paprika Mushroom Bake', 'Paprika', 'Mushrooms'),
    (105, 2, 'bowl', 'Parsley & Sweet Corn Quinoa', 'Parsley', 'Sweet corn'),
    (106, 2, 'salmon', 'Dill Salmon with Beetroot', 'Dill', 'Beetroot'),
    (107, 3, 'soup', 'Caraway Pumpkin & Carrot Soup', 'Caraway', 'Carrot'),
    (108, 3, 'chicken', 'Rosemary Chicken Orzo with Leek', 'Rosemary', 'Leek'),
    (109, 3, 'granola', 'Apple & Vanilla Yogurt Crunch', 'Vanilla', 'Apple'),
    (110, 4, 'pasta', 'Mountain Mushroom Pasta with Thyme', 'Thyme', 'Mushrooms'),
    (111, 4, 'chicken', 'Smoky Chicken & Sweet Corn Orzo', 'Smoked paprika', 'Sweet corn'),
    (112, 4, 'soup', 'Rosemary Pumpkin Soup with Leek', 'Rosemary', 'Leek'),
    (113, 5, 'bowl', 'Smoky Pepper Quinoa Salad', 'Smoked paprika', 'Bell pepper'),
    (114, 5, 'lasagna', 'Chili & Zucchini Spinach Lasagna', 'Chili flakes', 'Zucchini'),
    (115, 5, 'soup', 'Paprika Pumpkin Soup with Chickpeas', 'Paprika', 'Chickpeas'),
    (116, 6, 'pasta', 'Parsley & Sweet Pepper Pasta', 'Parsley', 'Bell pepper'),
    (117, 6, 'granola', 'Cinnamon Pear Yogurt with Berries', 'Cinnamon', 'Pear'),
    (118, 6, 'chicken', 'Chicken Orzo with Dill & Carrots', 'Dill', 'Carrot'),
    (119, 7, 'pasta', 'Palermo Tomato & Olive Pasta', 'Oregano', 'Olives'),
    (120, 7, 'salmon', 'Lemon Salmon with Mint & Zucchini', 'Mint', 'Zucchini'),
    (121, 7, 'bowl', 'Sicilian Basil & Eggplant Quinoa', 'Basil', 'Eggplant'),
    (122, 8, 'lasagna', 'Catania Eggplant & Oregano Bake', 'Oregano', 'Eggplant'),
    (123, 8, 'chicken', 'Basil Chicken Orzo with Olives', 'Basil', 'Olives'),
    (124, 8, 'granola', 'Mint & Apricot Breakfast Crunch', 'Mint', 'Apricot'),
    (125, 9, 'lasagna', 'Florentine Ricotta & Leek Lasagna', 'Nutmeg', 'Leek'),
    (126, 9, 'soup', 'Tuscan Pumpkin Soup with Lentils', 'Rosemary', 'Lentils'),
    (127, 9, 'pasta', 'Basil & Mushroom Tomato Pasta', 'Basil', 'Mushrooms'),
    (128, 10, 'bowl', 'Tuscan Herb & Olive Quinoa', 'Rosemary', 'Olives'),
    (129, 10, 'salmon', 'Parsley Salmon with Sweet Peppers', 'Parsley', 'Bell pepper'),
    (130, 10, 'chicken', 'Thyme Chicken Orzo with Zucchini', 'Thyme', 'Zucchini'),
    (131, 11, 'pasta', 'Milan Creamy Pasta with Peas', 'Nutmeg', 'Peas'),
    (132, 11, 'lasagna', 'Rosemary Pumpkin & Ricotta Bake', 'Rosemary', 'Pumpkin'),
    (133, 11, 'granola', 'Vanilla Pear & Berry Breakfast', 'Vanilla', 'Pear'),
    (134, 12, 'soup', 'Bergamo Mushroom & Pumpkin Soup', 'Thyme', 'Mushrooms'),
    (135, 12, 'chicken', 'Herbed Orzo with Chicken & Peas', 'Parsley', 'Peas'),
    (136, 12, 'salmon', 'Thyme Salmon & Leek Quinoa', 'Thyme', 'Leek')
)
INSERT INTO world_menu
SELECT d.id, c.city, c.country, c.latitude, c.longitude, d.base, d.title, d.seasoning, d.extra,
       c.region, (SELECT min(id) FROM dishes WHERE city_id = c.author_city)
FROM dishes d JOIN cities c USING (city_id);

-- Each base uses the matching local cover, with quantities for two servings.
CREATE TEMP TABLE world_bases (
    base text PRIMARY KEY,
    cover text, meal text, dish text, diet text,
    ingredients text[], quantities numeric[],
    method text, minutes integer, instructions text
) ON COMMIT DROP;

INSERT INTO world_bases VALUES
    ('salmon', 'salmon-avocado-bowl', 'DINNER', 'FISH', 'PESCATARIAN',
     ARRAY['Salmon','Quinoa','Avocado','Lemon','Olive oil'], ARRAY[280,120,1,1,15],
     'BAKE', 25, 'Simmer quinoa in water until tender. Brush the salmon with oil and bake at 200°C until cooked through. Flake over quinoa and add sliced avocado and lemon juice.'),
    ('soup', 'roasted-pumpkin-soup-unranked', 'LUNCH', 'SOUP', 'VEGETARIAN',
     ARRAY['Pumpkin','Garlic','Olive oil','Cream'], ARRAY[500,2,15,80],
     'BAKE', 35, 'Roast diced pumpkin and garlic with oil at 200°C until soft. Blend with cream and enough hot water for a smooth soup.'),
    ('granola', 'berry-yogurt-granola', 'BREAKFAST', 'BAKERY', 'VEGETARIAN',
     ARRAY['Yogurt','Granola','Mixed berries','Maple syrup'], ARRAY[300,80,100,15],
     'NO_HEAT', 5, 'Whisk maple syrup into the yogurt. Divide between two bowls and top with berries and crunchy granola.'),
    ('lasagna', 'spinach-ricotta-lasagna', 'DINNER', 'PASTA', 'VEGETARIAN',
     ARRAY['Lasagna sheets','Baby spinach','Ricotta','Cherry tomatoes','Olive oil'], ARRAY[150,180,200,350,15],
     'BAKE', 45, 'Soften chopped tomatoes in oil and wilt the spinach. Prepare the pasta sheets according to the packet. Layer the sheets with the vegetables and ricotta, finishing with tomato sauce. Bake at 190°C until bubbling and tender.'),
    ('tacos', 'chipotle-shrimp-tacos', 'LUNCH', 'SANDWICH', 'PESCATARIAN',
     ARRAY['Shrimp','Tortillas','Lemon','Olive oil'], ARRAY[250,4,1,15],
     'SAUTE', 15, 'Sauté peeled shrimp in oil until opaque throughout. Squeeze lemon over the shrimp and divide among warm tortillas.'),
    ('pasta', 'creamy-tomato-pasta', 'DINNER', 'PASTA', 'VEGETARIAN',
     ARRAY['Pasta','Cherry tomatoes','Garlic','Cream','Olive oil'], ARRAY[180,250,2,60,15],
     'BOIL', 20, 'Boil the pasta until al dente. Soften garlic and halved tomatoes in oil. Stir in the cream and toss with drained pasta.'),
    ('bowl', 'mediterranean-grain-bowl-unranked', 'SALAD', 'VEGETABLE', 'VEGAN',
     ARRAY['Quinoa','Chickpeas','Cherry tomatoes','Cucumber','Lemon','Olive oil'], ARRAY[120,140,120,1,1,20],
     'BOIL', 20, 'Rinse quinoa and simmer in water until fluffy. Cool slightly and fold in cooked chickpeas, sliced tomatoes and diced cucumber. Dress with lemon juice and olive oil.'),
    ('chicken', 'lemon-chicken-orzo-unranked', 'DINNER', 'MEAT', 'NON_FASTING',
     ARRAY['Boneless chicken breast','Orzo','Chicken stock','Lemon','Olive oil'], ARRAY[280,150,450,1,15],
     'SAUTE', 25, 'Dice the chicken and brown it in oil. Stir in the orzo and stock. Simmer until the chicken is cooked through and the orzo is tender. Finish with lemon zest and juice.');

CREATE TEMP TABLE world_extras (
    name text PRIMARY KEY,
    category text, unit text, quantity numeric, preparation text
) ON COMMIT DROP;

INSERT INTO world_extras VALUES
    ('Radish','VEGETABLES','G',70,'Slice the radishes into thin rounds.'),
    ('Nori','SEED_SEAWEED','G',4,'Snip the nori into thin strips.'),
    ('Sweet corn','VEGETABLES','G',100,'Drain the cooked sweet corn.'),
    ('Apple','FRUIT','G',120,'Core and dice the apple.'),
    ('Mushrooms','VEGETABLES','G',150,'Slice and sauté the mushrooms until browned.'),
    ('Cucumber','VEGETABLES','PCS',1,'Cut the cucumber into matchsticks.'),
    ('Avocado','FRUIT','PCS',1,'Peel and slice the avocado.'),
    ('Mango','FRUIT','G',140,'Peel and dice the mango.'),
    ('Pineapple','FRUIT','G',140,'Chop the pineapple into small pieces.'),
    ('Bell pepper','VEGETABLES','G',120,'Slice and sauté the bell pepper until tender.'),
    ('Olives','VEGETABLES','G',50,'Pit and slice the olives.'),
    ('Black beans','VEGETABLES','G',120,'Drain and rinse cooked black beans.'),
    ('Beetroot','VEGETABLES','G',120,'Dice the peeled, cooked beetroot.'),
    ('Pumpkin','VEGETABLES','G',160,'Dice the pumpkin and steam until tender.'),
    ('Leek','VEGETABLES','G',100,'Wash, slice and sauté the leek until soft.'),
    ('Peas','VEGETABLES','G',100,'Simmer the peas until tender and drain.'),
    ('Pear','FRUIT','G',120,'Core and slice the pear.'),
    ('Carrot','VEGETABLES','G',100,'Peel and grate the carrot.'),
    ('Apricot','FRUIT','G',90,'Remove the pits and slice the apricots.'),
    ('Zucchini','VEGETABLES','G',150,'Slice and sauté the zucchini until golden.'),
    ('Eggplant','VEGETABLES','G',160,'Dice and sauté the eggplant until soft.'),
    ('Pomegranate','FRUIT','G',60,'Separate the pomegranate seeds.'),
    ('Chickpeas','VEGETABLES','G',120,'Rinse and drain cooked chickpeas.'),
    ('Lentils','VEGETABLES','G',140,'Drain the cooked lentils.'),
    ('Dates','FRUIT','G',50,'Pit and finely chop the dates.'),
    ('Cherry tomatoes','VEGETABLES','G',120,'Halve the tomatoes.'),
    ('Shiitake','VEGETABLES','G',120,'Remove the stems and sauté the sliced shiitake until thoroughly cooked.'),
    ('Kimchi','VEGETABLES','G',80,'Drain and roughly chop the kimchi.'),
    ('Kiwi','FRUIT','G',120,'Peel and slice the kiwi.');

INSERT INTO ingredients (name, category_code, default_unit_code)
SELECT item.name, item.category, item.unit
FROM (
    SELECT name, category, unit FROM world_extras
    UNION SELECT seasoning, 'SPICES', 'TSP' FROM world_menu
) item
WHERE NOT EXISTS (SELECT 1 FROM ingredients i WHERE lower(i.name) = lower(item.name));

INSERT INTO locations (country, region, city, latitude, longitude)
SELECT DISTINCT m.country, m.region, m.city, m.latitude, m.longitude FROM world_menu m
WHERE NOT EXISTS (
    SELECT 1 FROM locations l WHERE l.country = m.country AND l.city = m.city AND l.latitude IS NOT NULL
      AND (m.region IS NULL OR l.region = m.region)
);

CREATE TEMP TABLE world_places ON COMMIT DROP AS
SELECT m.*, 'dishly_map_' || CASE WHEN m.id <= 100 THEN m.id ELSE m.author_place_id END AS username,
       (SELECT min(l.id) FROM locations l
        WHERE l.country = m.country AND l.city = m.city AND l.latitude IS NOT NULL
          AND (m.region IS NULL OR l.region = m.region)) AS origin
FROM world_menu m;

-- The trigger captures each demo author's region at publication. Offset the cities
-- so switching the source moves each recipe to a different marker.
INSERT INTO app_users (username, email, password_hash, activated_at, location_id)
SELECT DISTINCT m.username, m.username || '@dishly.demo.test', '!demo-account!', now(),
       author_place.origin
FROM world_places m JOIN world_places author_place ON author_place.id = m.author_place_id
ON CONFLICT DO NOTHING;

CREATE TEMP TABLE world_saved ON COMMIT DROP AS
WITH inserted AS (
    INSERT INTO recipes (author_id, title, meal_type_code, dish_type_code, diet_type_code, servings,
                         total_minutes, cover_image_path, story, origin_location_id, created_at)
    SELECT u.id, m.title, b.meal, b.dish, b.diet, 2, b.minutes + 10,
           '/dishly/home/' || b.cover || '.png',
           format('Inspired by %s, %s. A pairing of %s and %s for two.', m.city, m.country,
                  lower(m.seasoning), lower(m.extra)),
           m.origin, now() - make_interval(hours => 24 + (m.id * 37) % 601)
    FROM world_places m JOIN world_bases b USING (base)
    JOIN app_users u ON u.username = m.username AND u.email = m.username || '@dishly.demo.test'
    WHERE NOT EXISTS (SELECT 1 FROM recipes r WHERE r.author_id = u.id AND r.title = m.title)
    ORDER BY m.id
    RETURNING id, title
)
SELECT i.id AS recipe_id, m.id AS menu_id, m.extra, m.seasoning, b.*, e.preparation, e.quantity
FROM inserted i JOIN world_places m USING (title) JOIN world_bases b USING (base)
JOIN world_extras e ON e.name = m.extra;

INSERT INTO recipe_ratings (recipe_id, user_id, stars)
SELECT s.recipe_id, u.id, 3 + (s.menu_id + reviewer) % 3
FROM world_saved s CROSS JOIN generate_series(1, 2) reviewer
JOIN app_users u ON u.username = 'dishly_demo_reviewer_' || reviewer
                AND u.email = 'reviewer' || reviewer || '@dishly.demo.test'
WHERE s.menu_id > 100;

INSERT INTO recipe_ingredients (recipe_id, position, ingredient_id, quantity, unit_code)
SELECT s.recipe_id, item.position, i.id, item.amount, i.default_unit_code
FROM world_saved s
CROSS JOIN LATERAL unnest(s.ingredients || ARRAY[s.extra, s.seasoning],
    s.quantities || ARRAY[s.quantity, CASE WHEN s.seasoning IN ('Nutmeg','Vanilla','Allspice','Wasabi','Chili flakes')
                                          THEN 0.25 ELSE 1 END])
    WITH ORDINALITY AS item(name, amount, position)
JOIN LATERAL (
    SELECT id, default_unit_code FROM ingredients WHERE lower(name) = lower(item.name) ORDER BY id LIMIT 1
) i ON true;

INSERT INTO recipe_steps (recipe_id, position, title, instructions, preparation_type_code, duration_minutes)
SELECT recipe_id, 1, 'Prepare the ' || lower(extra), preparation, 'OTHER', 10 FROM world_saved
UNION ALL
SELECT recipe_id, 2, 'Prepare the dish',
       CASE WHEN base = 'lasagna' THEN
           replace(instructions, 'the vegetables', 'the vegetables, ' || lower(extra) || ', ' || lower(seasoning))
       ELSE instructions || ' ' || format(CASE base
           WHEN 'soup' THEN 'Blend in the %s and season with %s.'
           WHEN 'granola' THEN 'Top with %s and a sprinkle of %s.'
           WHEN 'tacos' THEN 'Add the %s and finish with %s.'
           ELSE 'Fold in the %s and season with %s before serving.'
       END, lower(extra), lower(seasoning)) END,
       method, minutes FROM world_saved;

DO $$
BEGIN
    IF (SELECT count(*) FROM world_places m
        JOIN app_users u ON u.username = m.username AND u.email = m.username || '@dishly.demo.test'
        JOIN recipes r ON r.author_id = u.id AND r.title = m.title
        WHERE r.origin_location_id = m.origin AND r.author_location_id IS NOT NULL) <> (SELECT count(*) FROM world_menu)
        OR EXISTS (SELECT 1 FROM world_saved s WHERE cardinality(s.ingredients) + 2 <>
                   (SELECT count(*) FROM recipe_ingredients ri WHERE ri.recipe_id = s.recipe_id))
    THEN RAISE EXCEPTION 'Incomplete map fixtures';
    END IF;
END $$;

COMMIT;
