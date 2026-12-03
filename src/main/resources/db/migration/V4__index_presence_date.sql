-- The dashboard's "today" list filters presence by date.
CREATE INDEX idx_presence_date ON presence (date);
