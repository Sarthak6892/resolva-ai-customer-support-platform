-- ==============================================================================
-- Resolva Platform - PostgreSQL Database Initialization
-- Executed automatically on first start of resolva-postgres container.
-- ==============================================================================

CREATE DATABASE resolva_auth_db;
CREATE DATABASE resolva_support_db;
CREATE DATABASE resolva_knowledge_db;
CREATE DATABASE resolva_notification_db;

\connect resolva_knowledge_db

CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS hstore;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
