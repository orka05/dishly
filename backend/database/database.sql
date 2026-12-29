BEGIN;

CREATE TABLE locations (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    country text CHECK (btrim(country) <> ''),
    region text CHECK (btrim(region) <> ''),
    city text CHECK (btrim(city) <> ''),
    latitude numeric(9,6) CHECK (latitude BETWEEN -90 AND 90),
    longitude numeric(9,6) CHECK (longitude BETWEEN -180 AND 180),
    CHECK (country IS NOT NULL OR region IS NOT NULL OR city IS NOT NULL OR latitude IS NOT NULL),
    CHECK ((latitude IS NULL) = (longitude IS NULL))
);

CREATE TABLE app_users (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username text NOT NULL CHECK (username = btrim(username) AND username <> '' AND username NOT LIKE '%@%'),
    email text NOT NULL CHECK (email = btrim(email) AND email ~ '^[^[:space:]@]+@[^[:space:]@]+$'),
    password_hash text NOT NULL CHECK (btrim(password_hash) <> ''),
    role text NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    activated_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    avatar_path text,
    location_id bigint REFERENCES locations,
    bio text
);
CREATE UNIQUE INDEX app_users_username_uq ON app_users (lower(username));
CREATE UNIQUE INDEX app_users_email_uq ON app_users (lower(email));

CREATE TABLE notifications (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipient_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    type text NOT NULL,
    message text NOT NULL CHECK (btrim(message) <> ''),
    link text,
    created_at timestamptz NOT NULL DEFAULT now(),
    is_read boolean NOT NULL DEFAULT false,
    expiry_ingredient_id bigint,
    expires_on date
);
CREATE INDEX notifications_inbox_idx ON notifications (recipient_id, created_at DESC, id DESC);

CREATE UNIQUE INDEX notifications_expiry_idx ON notifications (recipient_id, expiry_ingredient_id, expires_on)
    WHERE type = 'INGREDIENT_EXPIRY';

CREATE TABLE shopping_reminders (
    recipient_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    list_key text NOT NULL,
    message text NOT NULL,
    link text,
    due_at timestamptz NOT NULL,
    PRIMARY KEY (recipient_id, list_key)
);
CREATE INDEX shopping_reminders_due_idx ON shopping_reminders (due_at);

CREATE TABLE account_tokens (
    token_hash bytea PRIMARY KEY CHECK (octet_length(token_hash) = 32),
    user_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    purpose text NOT NULL CHECK (purpose IN ('ACTIVATION', 'PASSWORD_RESET')),
    expires_at timestamptz NOT NULL,
    used_at timestamptz
);
CREATE INDEX account_tokens_user_idx ON account_tokens (user_id, purpose);

CREATE TABLE meal_types (code text PRIMARY KEY, name text NOT NULL UNIQUE, updated_at timestamptz);
CREATE TABLE dish_types (code text PRIMARY KEY, name text NOT NULL UNIQUE, updated_at timestamptz);
CREATE TABLE diet_types (code text PRIMARY KEY, name text NOT NULL UNIQUE, updated_at timestamptz);
CREATE TABLE preparation_types (
    code text PRIMARY KEY,
    name text NOT NULL UNIQUE,
    updated_at timestamptz
);
CREATE TABLE ingredient_categories (code text PRIMARY KEY, name text NOT NULL UNIQUE, updated_at timestamptz);
CREATE TABLE measurement_units (code text PRIMARY KEY, name text NOT NULL UNIQUE);
CREATE TABLE allergens (code text PRIMARY KEY, name text NOT NULL UNIQUE, updated_at timestamptz);

CREATE TABLE ingredients (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL CHECK (btrim(name) <> ''),
    category_code text NOT NULL REFERENCES ingredient_categories,
    default_unit_code text NOT NULL REFERENCES measurement_units,
    brand text CHECK (btrim(brand) <> '')
);
CREATE TABLE ingredient_category_suggestions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    ingredient_id bigint NOT NULL REFERENCES ingredients ON DELETE CASCADE,
    suggested_by bigint REFERENCES app_users ON DELETE SET NULL,
    name text NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 120),
    explanation text CHECK (btrim(explanation) <> ''),
    status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    created_at timestamptz NOT NULL DEFAULT now(),
    reviewed_at timestamptz,
    approved_name text CHECK (approved_name IS NULL OR (status = 'ACCEPTED' AND char_length(btrim(approved_name)) BETWEEN 1 AND 120)),
    CHECK ((status = 'PENDING') = (reviewed_at IS NULL))
);

CREATE TABLE user_ingredients (
    user_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    ingredient_id bigint NOT NULL REFERENCES ingredients ON DELETE CASCADE,
    brand text CHECK (btrim(brand) <> ''),
    quantity numeric(12,3) CHECK (quantity > 0),
    unit_code text REFERENCES measurement_units,
    expires_on date,
    PRIMARY KEY (user_id, ingredient_id)
);
CREATE INDEX user_ingredients_expiry_idx ON user_ingredients (expires_on) WHERE expires_on IS NOT NULL;

CREATE TABLE shopping_lists (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    name text NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 120),
    created_at timestamptz NOT NULL DEFAULT now(),
    planned_date date,
    reminder_at timestamptz,
    permanent boolean NOT NULL DEFAULT false,
    archived_at timestamptz,
    CHECK (reminder_at IS NULL OR planned_date IS NOT NULL)
);
CREATE INDEX shopping_lists_active_idx ON shopping_lists (user_id, id DESC) WHERE archived_at IS NULL;

CREATE TABLE shopping_list_items (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    list_id bigint NOT NULL REFERENCES shopping_lists ON DELETE CASCADE,
    ingredient_id bigint NOT NULL REFERENCES ingredients,
    quantity numeric(12,3) NOT NULL CHECK (quantity > 0),
    unit_code text NOT NULL REFERENCES measurement_units,
    purchased boolean NOT NULL DEFAULT false,
    UNIQUE (list_id, ingredient_id, unit_code)
);

CREATE TABLE ingredient_allergens (
    ingredient_id bigint NOT NULL REFERENCES ingredients ON DELETE CASCADE,
    allergen_code text NOT NULL REFERENCES allergens,
    PRIMARY KEY (ingredient_id, allergen_code)
);

CREATE TABLE recipes (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author_id bigint NOT NULL REFERENCES app_users,
    title text NOT NULL CHECK (btrim(title) <> ''),
    meal_type_code text NOT NULL REFERENCES meal_types,
    dish_type_code text NOT NULL REFERENCES dish_types,
    diet_type_code text NOT NULL REFERENCES diet_types,
    servings integer NOT NULL CHECK (servings > 0),
    total_minutes integer NOT NULL CHECK (total_minutes > 0),
    cover_image_path text NOT NULL CHECK (btrim(cover_image_path) <> ''),
    video_location text,
    story text,
    author_location_id bigint REFERENCES locations,
    origin_location_id bigint REFERENCES locations,
    original_recipe_id bigint REFERENCES recipes ON DELETE SET NULL,
    modification_notes text,
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (original_recipe_id <> id)
);
CREATE INDEX recipes_recent_idx ON recipes (created_at DESC, id DESC);
CREATE INDEX recipes_author_idx ON recipes (author_id);
CREATE INDEX recipes_author_location_idx ON recipes (author_location_id);
CREATE INDEX recipes_origin_location_idx ON recipes (origin_location_id);

CREATE FUNCTION capture_recipe_author_location() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    SELECT location_id INTO NEW.author_location_id
    FROM app_users WHERE id = NEW.author_id;
    RETURN NEW;
END;
$$;

CREATE TRIGGER recipes_capture_author_location
BEFORE INSERT ON recipes
FOR EACH ROW EXECUTE FUNCTION capture_recipe_author_location();

CREATE TABLE recipe_ingredients (
    recipe_id bigint NOT NULL REFERENCES recipes ON DELETE CASCADE,
    position integer NOT NULL CHECK (position > 0),
    ingredient_id bigint NOT NULL REFERENCES ingredients,
    quantity numeric(12,3) CHECK (quantity > 0),
    unit_code text REFERENCES measurement_units,
    notes text,
    PRIMARY KEY (recipe_id, position),
    CHECK ((quantity IS NULL) = (unit_code IS NULL))
);

CREATE TABLE recipe_images (
    recipe_id bigint NOT NULL REFERENCES recipes ON DELETE CASCADE,
    position integer NOT NULL CHECK (position > 0),
    image_path text NOT NULL CHECK (btrim(image_path) <> ''),
    PRIMARY KEY (recipe_id, position)
);

CREATE TABLE recipe_steps (
    recipe_id bigint NOT NULL REFERENCES recipes ON DELETE CASCADE,
    position integer NOT NULL CHECK (position > 0),
    title text,
    instructions text NOT NULL CHECK (btrim(instructions) <> ''),
    preparation_type_code text NOT NULL REFERENCES preparation_types,
    duration_minutes integer CHECK (duration_minutes > 0),
    PRIMARY KEY (recipe_id, position),
    CHECK (duration_minutes IS NOT NULL OR preparation_type_code IN ('NO_HEAT', 'OTHER'))
);

CREATE TABLE recipe_step_images (
    recipe_id bigint NOT NULL,
    step_position integer NOT NULL,
    position integer NOT NULL CHECK (position > 0),
    image_path text NOT NULL CHECK (btrim(image_path) <> ''),
    PRIMARY KEY (recipe_id, step_position, position),
    FOREIGN KEY (recipe_id, step_position) REFERENCES recipe_steps ON DELETE CASCADE
);

CREATE TABLE recipe_ratings (
    recipe_id bigint NOT NULL REFERENCES recipes ON DELETE CASCADE,
    user_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    stars smallint NOT NULL CHECK (stars BETWEEN 1 AND 5),
    PRIMARY KEY (recipe_id, user_id)
);

-- Private collection of recipes a user marked as favorite.
CREATE TABLE favorite_recipes (
    user_id bigint NOT NULL REFERENCES app_users ON DELETE CASCADE,
    recipe_id bigint NOT NULL REFERENCES recipes ON DELETE CASCADE,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, recipe_id)
);

CREATE VIEW recipe_allergens AS
SELECT DISTINCT ri.recipe_id, a.code AS allergen_code, a.name AS allergen_name
FROM recipe_ingredients ri
JOIN ingredient_allergens ia ON ia.ingredient_id = ri.ingredient_id
JOIN allergens a ON a.code = ia.allergen_code;

CREATE VIEW recipe_cards AS
SELECT r.id, r.title, r.author_id, u.username AS author_username,
       mt.name AS meal_type, dt.name AS dish_type, diet.name AS diet_type,
       r.servings, r.total_minutes, r.cover_image_path, r.created_at,
       coalesce(a.allergen_names, ARRAY[]::text[]) AS allergens,
       rr.average_rating, coalesce(rr.rating_count, 0) AS rating_count
FROM recipes r
JOIN app_users u ON u.id = r.author_id
JOIN meal_types mt ON mt.code = r.meal_type_code
JOIN dish_types dt ON dt.code = r.dish_type_code
JOIN diet_types diet ON diet.code = r.diet_type_code
LEFT JOIN (
    SELECT recipe_id, round(avg(stars), 2) AS average_rating, count(*) AS rating_count
    FROM recipe_ratings GROUP BY recipe_id
) rr ON rr.recipe_id = r.id
LEFT JOIN (
    SELECT recipe_id, array_agg(allergen_name ORDER BY allergen_name) AS allergen_names
    FROM recipe_allergens GROUP BY recipe_id
) a ON a.recipe_id = r.id;

CREATE TABLE content_reports (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reporter_id bigint NOT NULL REFERENCES app_users,
    recipe_id bigint,
    profile_id bigint,
    target_title text NOT NULL,
    target_type text NOT NULL,
    CONSTRAINT content_reports_target_check CHECK (
        (target_type IN ('RECIPE', 'PHOTO') AND recipe_id IS NOT NULL AND profile_id IS NULL)
        OR (target_type = 'AVATAR' AND recipe_id IS NULL AND profile_id IS NOT NULL AND profile_id <> reporter_id)
    ),
    target_ref text NOT NULL,
    reason text NOT NULL CHECK (btrim(reason) <> ''),
    created_at timestamptz NOT NULL DEFAULT now(),
    status text NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'))
);
-- Preserve the reported identity and title even after content removal.
CREATE INDEX content_reports_owner_idx ON content_reports (reporter_id, created_at DESC, id DESC);

ALTER TABLE content_reports
    ADD COLUMN decided_at timestamptz,
    ADD COLUMN decided_by bigint REFERENCES app_users,
    ADD COLUMN rejection_reason text,
    ADD COLUMN content_removed boolean NOT NULL DEFAULT false,
    ADD CONSTRAINT report_removal_check CHECK (NOT content_removed OR status = 'ACCEPTED');
CREATE INDEX content_reports_status_idx ON content_reports (status, created_at DESC);

COMMIT;
