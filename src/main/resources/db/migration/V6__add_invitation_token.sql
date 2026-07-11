ALTER TABLE event_guests ADD COLUMN invitation_token VARCHAR(64) NULL;
ALTER TABLE event_guests ADD COLUMN invitation_sent_at TIMESTAMP NULL;
CREATE UNIQUE INDEX idx_event_guests_invitation_token ON event_guests(invitation_token);
