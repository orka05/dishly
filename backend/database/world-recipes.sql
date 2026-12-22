-- Optional world map fixtures. Run after database.sql and seed.sql, with UTF-8 input.
-- These are fictional recipe variations with approximate city centers, not claims
-- about a dish's historical origin. Only new demo recipes get ingredients and steps.
BEGIN;

CREATE TEMP TABLE world_menu (
    id integer PRIMARY KEY,
    city text NOT NULL,
    country text NOT NULL,
    latitude numeric NOT NULL,
    longitude numeric NOT NULL,
    base text NOT NULL,
    title text UNIQUE NOT NULL,
    seasoning text NOT NULL,
    extra text NOT NULL
) ON COMMIT DROP;

INSERT INTO world_menu VALUES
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

INSERT INTO locations (country, city, latitude, longitude)
SELECT m.country, m.city, m.latitude, m.longitude FROM world_menu m
WHERE NOT EXISTS (
    SELECT 1 FROM locations l WHERE l.country = m.country AND l.city = m.city AND l.latitude IS NOT NULL
);

CREATE TEMP TABLE world_places ON COMMIT DROP AS
SELECT m.*, 'dishly_map_' || m.id AS username,
       (SELECT min(l.id) FROM locations l
        WHERE l.country = m.country AND l.city = m.city AND l.latitude IS NOT NULL) AS origin
FROM world_menu m;

-- The trigger captures each demo author's region at publication. Offset the cities
-- so switching the source moves each recipe to a different marker.
INSERT INTO app_users (username, email, password_hash, activated_at, location_id)
SELECT m.username, m.username || '@dishly.demo.test', '!demo-account!', now(),
       author_place.origin
FROM world_places m JOIN world_places author_place ON author_place.id = 1 + (m.id + 22) % 100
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
SELECT i.id AS recipe_id, m.extra, m.seasoning, b.*, e.preparation, e.quantity
FROM inserted i JOIN world_places m USING (title) JOIN world_bases b USING (base)
JOIN world_extras e ON e.name = m.extra;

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
        WHERE r.origin_location_id = m.origin AND r.author_location_id IS NOT NULL) <> 100
        OR EXISTS (SELECT 1 FROM world_saved s WHERE cardinality(s.ingredients) + 2 <>
                   (SELECT count(*) FROM recipe_ingredients ri WHERE ri.recipe_id = s.recipe_id))
    THEN RAISE EXCEPTION 'Incomplete map fixtures';
    END IF;
END $$;
COMMIT;
