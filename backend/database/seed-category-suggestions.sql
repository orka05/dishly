BEGIN;

INSERT INTO app_users (username, email, password_hash)
VALUES
    ('demo_ana.petrovic', 'ana.petrovic@dishly.demo.test', '!'),
    ('demo_marko.j', 'marko.j@dishly.demo.test', '!'),
    ('demo_milica.k', 'milica.k@dishly.demo.test', '!')
ON CONFLICT DO NOTHING;

INSERT INTO ingredients (name, category_code, default_unit_code)
SELECT demo.name, demo.category, demo.unit
FROM (VALUES
    ('Oat drink', 'DAIRY', 'ML'), ('Chickpeas', 'VEGETABLES', 'G'), ('Chia seeds', 'GRAINS', 'G'),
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

COMMIT;
