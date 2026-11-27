-- Usage (SQL*Plus / SQLcl, from this folder, as the schema owner):  @run_all.sql
SET DEFINE OFF
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT FAILURE ROLLBACK
@01_create_tables.sql
@02_constraints_indexes.sql
@03_sample_data.sql
@04_financial_package.sql
PROMPT Schema installed. Run tests/database/db_tests.sql to verify.
