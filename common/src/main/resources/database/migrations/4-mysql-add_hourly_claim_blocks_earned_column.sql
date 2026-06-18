-- Add the hourly claim blocks earned column
ALTER TABLE `%user_data%` ADD COLUMN `hourly_claim_blocks_earned` bigint DEFAULT 0;
