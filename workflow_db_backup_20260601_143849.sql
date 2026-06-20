--
-- PostgreSQL database dump
--

\restrict 3aZfmNqgCeO44D4ihvdvVyeRmeazupdUnc3NI9vWYtpwuG4ffkAMolHEvy3bi5r

-- Dumped from database version 16.13
-- Dumped by pg_dump version 18.4

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Data for Name: workflows; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.workflows (id, proyecto_id, agente_id, creado_por, nombre, descripcion, version, estado, trigger_type, cron_expression, webhook_secret, adjacency_matrix, created_at, updated_at) FROM stdin;
0a3893e9-c653-4daa-b7f3-f6a9ba0cd07c	\N	\N	\N	Code node	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"8506c3d9-89a5-4d36-9e1c-50735022a23d","to":"f077faa4-2643-46d4-beb2-3a9f101fac51","condition":null,"label":null},{"from":"f077faa4-2643-46d4-beb2-3a9f101fac51","to":"56b0ce87-afab-4981-a3bf-5b27bcb7f4be","condition":null,"label":null}]}	2026-05-20 22:36:17.076888	2026-05-20 22:36:17.166658
33b3b233-50e7-4a78-a454-620afd390aa8	\N	\N	\N	Flujo code + if	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"82d4de8d-fdd7-49a5-af11-9aa4e838316b","to":"f7b5b62f-30af-4ff1-896e-b00c9b3ace73","condition":null,"label":null},{"from":"f7b5b62f-30af-4ff1-896e-b00c9b3ace73","to":"f681f6e1-4798-4e2c-966e-353a64dc466d","condition":null,"label":null},{"from":"f681f6e1-4798-4e2c-966e-353a64dc466d","to":"12e74343-7d7e-40dd-bd61-abae5ec20b81","condition":"T(java.lang.Double).parseDouble((#inputs['result'] == null ? '' : #inputs['result'].toString())) < 100","label":"Condicion 1"},{"from":"f681f6e1-4798-4e2c-966e-353a64dc466d","to":"e93b07d2-fc20-4701-80ce-39da981b1241","condition":"T(java.lang.Double).parseDouble((#inputs['result'] == null ? '' : #inputs['result'].toString())) >= 100","label":"Condicion 2"}]}	2026-05-20 23:32:01.80087	2026-05-22 14:24:17.536318
3e56e047-0376-471b-b837-0e54cb199e4d	\N	\N	\N	Parallel Test	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"1da1d429-3d06-488b-9e8d-f1c713587bb8","to":"148846e9-0cbc-4592-99c4-88553ef98dbc","condition":null,"label":null}]}	2026-05-21 01:36:09.780963	2026-05-21 01:37:11.179508
a3a7464c-723f-4b02-a996-9673d64206a7	\N	\N	\N	Mail User	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"ea6a2fcb-8970-4dbc-ab3e-2f4c2407c2a2","to":"30349417-c953-49c8-898d-17c735c5513e","condition":null,"label":null},{"from":"30349417-c953-49c8-898d-17c735c5513e","to":"c3bcd2a3-f9ea-4561-adf4-bab2b851ac76","condition":null,"label":null}]}	2026-05-22 02:18:32.50353	2026-05-22 02:47:03.362099
90819eb9-cf57-44ec-8bd4-0e8b958342f7	\N	\N	\N	get me	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"a6b3a7f4-43a7-4560-9e1f-89425868247b","to":"29985f95-1461-4e06-85e9-0b4dd0302859","condition":null,"label":null}]}	2026-05-22 03:04:19.948792	2026-05-22 03:04:20.04078
e05efcdb-341d-4046-b298-728cecc535f3	\N	\N	\N	Demo GitLab MCP en nodo AI	Workflow de prueba: trigger manual -> nodo AI con herramientas MCP de GitLab adjuntas para buscar repositorios y leer archivos.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"01c34838-9163-48cd-8b65-39c816bd040c","to":"3720d037-8cbc-453a-b9e8-2ead0291e934","condition":null,"label":null},{"from":"3720d037-8cbc-453a-b9e8-2ead0291e934","to":"9cc9f8a8-99e3-48c1-87ca-7372fc0b6bf6","condition":null,"label":"__ai_tool_attachment"}]}	2026-05-22 06:29:44.581221	2026-05-22 06:30:46.355986
793634ca-41b9-4293-b1c0-30466d56ef9a	\N	\N	\N	Dia a dia dev con GitLab MCP y HITL	Workflow elaborado para representar la rutina diaria de un desarrollador: intake, investigacion GitLab MCP, normalizacion con codigo, decision de riesgo, revision humana opcional, trabajo paralelo, tool execution y cierre AI.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"da296b44-8db2-4419-9d90-4df4f41d7ac9","to":"435eb394-b12e-458d-b199-666adde9edc7","condition":null,"label":null},{"from":"435eb394-b12e-458d-b199-666adde9edc7","to":"6ae905e2-91ea-4024-83bb-21ff1cf79bfe","condition":null,"label":"__ai_tool_attachment"},{"from":"435eb394-b12e-458d-b199-666adde9edc7","to":"6a33ec55-2b87-4268-b116-ecd42ac0dc7b","condition":null,"label":null},{"from":"6a33ec55-2b87-4268-b116-ecd42ac0dc7b","to":"0e2d6ff6-2838-469b-a5ac-63c2377c5649","condition":null,"label":null},{"from":"0e2d6ff6-2838-469b-a5ac-63c2377c5649","to":"4fff4fc1-c8bd-4d1f-bcbd-26658642fe86","condition":"requires_review","label":"requires_review"},{"from":"0e2d6ff6-2838-469b-a5ac-63c2377c5649","to":"1a633e1a-fa18-46be-a514-7ce51f67ce60","condition":"fast_track","label":"fast_track"},{"from":"4fff4fc1-c8bd-4d1f-bcbd-26658642fe86","to":"1a633e1a-fa18-46be-a514-7ce51f67ce60","condition":null,"label":null},{"from":"1a633e1a-fa18-46be-a514-7ce51f67ce60","to":"28d3f952-31b7-4771-a84c-0a073a76f171","condition":null,"label":null},{"from":"28d3f952-31b7-4771-a84c-0a073a76f171","to":"308a6a2b-bb59-462c-b9d2-d3fd3c4f74c6","condition":null,"label":null}]}	2026-05-22 06:56:25.662271	2026-05-22 06:56:25.889327
45a1ab92-f9e0-400c-a182-e71fa8f151c4	\N	\N	\N	Release flow	Workflow complejo para preparar una liberacion: intake, analisis AI sin herramientas, score con codigo, transformacion estructurada, gate de riesgo, aprobacion humana opcional, trabajo paralelo y cierre ejecutivo. No usa TOOL_NODE, INTERNAL_TOOL_NODE ni herramientas en nodos AI.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"8af75f65-acd1-42c3-8bde-d0c027461a81","to":"fd661496-d87b-4428-a497-c2cbca1dc878","condition":null,"label":null},{"from":"fd661496-d87b-4428-a497-c2cbca1dc878","to":"18456217-8707-40cf-ae7b-95523baffdfe","condition":null,"label":null},{"from":"18456217-8707-40cf-ae7b-95523baffdfe","to":"f5f87433-3367-4209-ba81-56bf598e5672","condition":null,"label":null},{"from":"f5f87433-3367-4209-ba81-56bf598e5672","to":"ea3b7ce6-a15b-4ae2-905a-acc0ce0cec4a","condition":null,"label":null},{"from":"ea3b7ce6-a15b-4ae2-905a-acc0ce0cec4a","to":"64145b32-ab6c-4fb8-8bfb-d8b22add2b38","condition":"(#inputs['risk_level'] == null ? '' : #inputs['risk_level'].toString()) == 'needs_approval'","label":"Condicion 1"},{"from":"ea3b7ce6-a15b-4ae2-905a-acc0ce0cec4a","to":"a92559c2-1988-4bd1-b736-88bae3779879","condition":"(#inputs['risk_level'] == null ? '' : #inputs['risk_level'].toString()) == 'auto_continue'","label":"Condicion 2"},{"from":"64145b32-ab6c-4fb8-8bfb-d8b22add2b38","to":"a92559c2-1988-4bd1-b736-88bae3779879","condition":null,"label":null},{"from":"a92559c2-1988-4bd1-b736-88bae3779879","to":"149ebd8e-d513-4eed-bb60-5c05f68ce50f","condition":null,"label":null}]}	2026-05-22 07:43:46.340146	2026-05-22 07:45:45.485454
b1d419da-2a08-4016-86f9-aa55dbc938cf	\N	\N	\N	Postmortem incidente	Workflow complejo para gestionar un postmortem: normalizacion con codigo, analisis AI sin herramientas, decision por severidad, aprobacion humana opcional, trabajo paralelo, transformacion final y cierre. No usa TOOL_NODE, INTERNAL_TOOL_NODE ni herramientas en nodos AI.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"4b85f7b8-93f2-486b-94cf-4fd98f5b5c3a","to":"f0473f2c-c1d0-4249-a349-9164e9987336","condition":null,"label":null},{"from":"f0473f2c-c1d0-4249-a349-9164e9987336","to":"278196cd-174b-4d69-9095-c0596846dc45","condition":null,"label":null},{"from":"278196cd-174b-4d69-9095-c0596846dc45","to":"5e9bd20d-6235-46aa-bfd1-5dc785204b98","condition":null,"label":null},{"from":"5e9bd20d-6235-46aa-bfd1-5dc785204b98","to":"2f5db03b-f083-474f-b6a6-20c1606cdc37","condition":"(#inputs['severity'] == null ? '' : #inputs['severity'].toString()) == 'needs_approval'","label":"Condicion 1"},{"from":"5e9bd20d-6235-46aa-bfd1-5dc785204b98","to":"bde1f363-8547-4fc9-bf58-36b594734ef8","condition":"(#inputs['severity'] == null ? '' : #inputs['severity'].toString()) == 'auto_continue'","label":"Condicion 2"},{"from":"2f5db03b-f083-474f-b6a6-20c1606cdc37","to":"bde1f363-8547-4fc9-bf58-36b594734ef8","condition":null,"label":null},{"from":"bde1f363-8547-4fc9-bf58-36b594734ef8","to":"f561e5c0-c209-409d-bd8f-d83f7a5daa59","condition":null,"label":null},{"from":"f561e5c0-c209-409d-bd8f-d83f7a5daa59","to":"9cd68c8d-fcb9-47b9-a277-fbc7938e192f","condition":null,"label":null}]}	2026-05-22 07:43:46.667939	2026-05-22 07:45:26.121368
cfa0a02c-65cc-4e2c-b432-318d52ca8ec8	\N	\N	\N	Parallel Test	Sin descripción	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"2a5810cd-646c-4b8c-a405-44374f2e2b15","to":"4cde9e81-69fc-45a6-9f8c-ea6415f11619","condition":null,"label":null}]}	2026-05-22 15:10:40.819017	2026-05-22 15:10:40.914726
51aac7f8-21c0-4054-a9ae-41be72c34df0	\N	\N	\N	Triage bug simple	Workflow para clasificar un bug, calcular prioridad con un agente, decidir si requiere revision y cerrar con una accion concreta.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"ada418c8-2049-47cd-b69c-38398dda165f","to":"ce691213-45b7-40ac-bb89-ab53ed3a9c61","condition":null,"label":null},{"from":"ce691213-45b7-40ac-bb89-ab53ed3a9c61","to":"83e652b1-e4b9-4a97-a772-f4b505fa3e84","condition":null,"label":null},{"from":"83e652b1-e4b9-4a97-a772-f4b505fa3e84","to":"845eeed1-ba41-455f-ab59-3f56a68bd551","condition":"#state['decision.83e652b1-e4b9-4a97-a772-f4b505fa3e84.route'] == 'needs_review'","label":"needs_review"},{"from":"83e652b1-e4b9-4a97-a772-f4b505fa3e84","to":"451e1542-37af-4537-8626-6b49a109fc61","condition":"#state['decision.83e652b1-e4b9-4a97-a772-f4b505fa3e84.route'] == 'auto_close'","label":"auto_close"}]}	2026-05-22 15:11:30.324887	2026-05-22 15:28:16.564323
6ad4dbf2-d065-4ce2-8116-b91c621d59bc	\N	\N	\N	Plan sprint simple	Workflow para recibir una meta de sprint, desglosarla, calcular carga aproximada y cerrar un plan de ejecucion.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"98c8b37b-54ec-4e4c-ba71-5e5d2ad05882","to":"cb090ab0-b34e-4b74-af92-eb6fd9776cf1","condition":null,"label":null},{"from":"cb090ab0-b34e-4b74-af92-eb6fd9776cf1","to":"29c78706-1cf0-48b9-8877-a1a065d2eba2","condition":null,"label":null},{"from":"29c78706-1cf0-48b9-8877-a1a065d2eba2","to":"a417b402-3e39-4ed2-bc30-60f1a3f456bd","condition":"trim_scope","label":"trim_scope"},{"from":"29c78706-1cf0-48b9-8877-a1a065d2eba2","to":"290925c5-dbb8-4f3a-b411-48b0c7ceb3a9","condition":"plan_ok","label":"plan_ok"}]}	2026-05-22 15:11:30.447261	2026-05-22 15:17:44.247414
e557fb3a-3aa6-460a-a74d-879dc5ea023f	\N	\N	\N	QA smoke simple	Workflow para preparar smoke testing, evaluar riesgo de ejecucion y cerrar checklist de QA.	1	DRAFT	MANUAL	\N	\N	{"edges":[{"from":"92616bab-a78a-4f3a-94cb-02c66fea1dfe","to":"e35c6ee2-334a-448a-8ebd-bcb58cbb0c6e","condition":null,"label":null},{"from":"e35c6ee2-334a-448a-8ebd-bcb58cbb0c6e","to":"e857fe72-4f84-4119-ba90-1487105b2c13","condition":null,"label":null},{"from":"e857fe72-4f84-4119-ba90-1487105b2c13","to":"a56ec967-940f-4d4a-83e9-6d7092197f2d","condition":"needs_signoff","label":"needs_signoff"},{"from":"e857fe72-4f84-4119-ba90-1487105b2c13","to":"0c8a11ab-2327-4610-b4e2-fafb3fd64918","condition":"ready","label":"ready"}]}	2026-05-22 15:11:30.551728	2026-05-22 15:17:44.313237
\.


--
-- Data for Name: nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.nodes (id, name, type, positionx, positiony, description, enabled, timeout, max_retries, retry_delay, workflow_id) FROM stdin;
56b0ce87-afab-4981-a3bf-5b27bcb7f4be	Plantilla AI	AI_NODE	666	389		t	30	3	5	0a3893e9-c653-4daa-b7f3-f6a9ba0cd07c
f077faa4-2643-46d4-beb2-3a9f101fac51	Plantilla Code	CODE_NODE	375	379		t	30	3	5	0a3893e9-c653-4daa-b7f3-f6a9ba0cd07c
8506c3d9-89a5-4d36-9e1c-50735022a23d	Plantilla Trigger	TRIGGER_NODE	47	356		t	30	3	5	0a3893e9-c653-4daa-b7f3-f6a9ba0cd07c
12e74343-7d7e-40dd-bd61-abae5ec20b81	Plantilla AI	AI_NODE	999	206		t	30	3	5	33b3b233-50e7-4a78-a454-620afd390aa8
e93b07d2-fc20-4701-80ce-39da981b1241	Plantilla AI	AI_NODE	1127	529		t	30	3	5	33b3b233-50e7-4a78-a454-620afd390aa8
f7b5b62f-30af-4ff1-896e-b00c9b3ace73	Plantilla Code	CODE_NODE	235	262		t	30	3	5	33b3b233-50e7-4a78-a454-620afd390aa8
f681f6e1-4798-4e2c-966e-353a64dc466d	Plantilla Decision	DECISION_NODE	663	352		t	30	3	5	33b3b233-50e7-4a78-a454-620afd390aa8
82d4de8d-fdd7-49a5-af11-9aa4e838316b	Plantilla Trigger	TRIGGER_NODE	138	38		t	30	3	5	33b3b233-50e7-4a78-a454-620afd390aa8
47ca3635-530a-4dab-b971-00054d64d0cc	Plantilla AI	AI_NODE	514	413		t	30	3	5	3e56e047-0376-471b-b837-0e54cb199e4d
db0976e8-1b9e-4aa8-ba1b-66c46ffa4aa6	Plantilla AI	AI_NODE	514	493		t	30	3	5	3e56e047-0376-471b-b837-0e54cb199e4d
148846e9-0cbc-4592-99c4-88553ef98dbc	Plantilla Parallel Execution	PARALLEL_EXECUTION_NODE	466	271		t	30	3	5	3e56e047-0376-471b-b837-0e54cb199e4d
1da1d429-3d06-488b-9e8d-f1c713587bb8	Plantilla Trigger	TRIGGER_NODE	12	289		t	30	3	5	3e56e047-0376-471b-b837-0e54cb199e4d
fd661496-d87b-4428-a497-c2cbca1dc878	Analista release sin herramientas	AI_NODE	360	160	Analiza alcance, riesgos y preguntas abiertas usando solo el estado del workflow.	t	120	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
149ebd8e-d513-4eed-bb60-5c05f68ce50f	Cierre release readiness	AI_NODE	1980	420	Sintetiza decision final, riesgos residuales y siguientes pasos.	t	120	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
2b4f599e-613d-4790-8c84-5c3d87024ff1	Paralelo: plan QA	AI_NODE	1748	562	Subtarea paralela para plan de validacion QA.	t	90	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
7ec38953-8852-46bd-962f-f29c4eb063ef	Paralelo: plan rollback	AI_NODE	1748	642	Subtarea paralela para estrategia de rollback.	t	90	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
e4e48ded-c40d-4af4-bef0-dd69959fc7e2	Paralelo: matriz comunicacion	CODE_NODE	1420	580	Genera matriz de comunicacion deterministica.	t	45	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
18456217-8707-40cf-ae7b-95523baffdfe	Score deterministico de release	CODE_NODE	650	160	Calcula score y route hint con reglas locales sin acceso externo.	t	45	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
ea3b7ce6-a15b-4ae2-905a-acc0ce0cec4a	Gate de readiness	DECISION_NODE	1160	160	Rutea por riesgo declarado: high/critical requieren aprobacion humana.	t	30	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
64145b32-ab6c-4fb8-8bfb-d8b22add2b38	Aprobacion release manager	HUMAN_IN_THE_LOOP_NODE	1420	70	Pide aprobacion antes de continuar si el release es de alto riesgo.	t	3600	0	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
a92559c2-1988-4bd1-b736-88bae3779879	Trabajo paralelo release	PARALLEL_EXECUTION_NODE	1700	420	Ejecuta QA, rollback y comunicacion en paralelo.	t	120	1	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
f5f87433-3367-4209-ba81-56bf598e5672	Ficha ejecutiva de release	TRANSFORMATION_NODE	900	160	Mapea los datos clave del release a una ficha estructurada.	t	30	0	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
8af75f65-acd1-42c3-8bde-d0c027461a81	Intake de release	TRIGGER_NODE	80	260	Recibe release, alcance, riesgo, pruebas, cobertura, owner y rollback.	t	30	0	5	45a1ab92-f9e0-400c-a182-e71fa8f151c4
451e1542-37af-4537-8626-6b49a109fc61	Ruta bug cierre rapido	AI_NODE	900	300	Cierra la rama de bugs de bajo riesgo con siguiente accion concreta.	t	90	1	5	51aac7f8-21c0-4054-a9ae-41be72c34df0
845eeed1-ba41-455f-ab59-3f56a68bd551	Ruta bug requiere revision	AI_NODE	900	70	Cierra la rama de bugs de mayor riesgo con plan de revision humana.	t	90	1	5	51aac7f8-21c0-4054-a9ae-41be72c34df0
ce691213-45b7-40ac-bb89-ab53ed3a9c61	Agente prioridad bug	AI_NODE	422	112	Calcula prioridad P1/P2/P3 con un agente y emite route_hint para el gate.	t	90	1	5	51aac7f8-21c0-4054-a9ae-41be72c34df0
83e652b1-e4b9-4a97-a772-f4b505fa3e84	Gate prioridad bug	DECISION_NODE	900	160	Rutea usando el route_hint de prioridad calculado por el agente.	t	30	1	5	51aac7f8-21c0-4054-a9ae-41be72c34df0
ada418c8-2049-47cd-b69c-38398dda165f	Intake bug	TRIGGER_NODE	80	220	Recibe bug, severidad, area, cliente afectado y contexto.	t	30	0	5	51aac7f8-21c0-4054-a9ae-41be72c34df0
290925c5-dbb8-4f3a-b411-48b0c7ceb3a9	Ruta sprint plan OK	AI_NODE	900	300	Cierra la rama donde el sprint puede avanzar con el plan propuesto.	t	90	1	5	6ad4dbf2-d065-4ce2-8116-b91c621d59bc
a417b402-3e39-4ed2-bc30-60f1a3f456bd	Ruta sprint recortar alcance	AI_NODE	900	70	Cierra la rama donde el sprint requiere recorte de alcance.	t	90	1	5	6ad4dbf2-d065-4ce2-8116-b91c621d59bc
cb090ab0-b34e-4b74-af92-eb6fd9776cf1	Estimacion capacidad	CODE_NODE	650	160	Calcula ruta segun capacidad y riesgo.	t	45	1	5	6ad4dbf2-d065-4ce2-8116-b91c621d59bc
29c78706-1cf0-48b9-8877-a1a065d2eba2	Gate alcance sprint	DECISION_NODE	900	160	Decide entre recortar alcance o continuar con plan normal.	t	30	1	5	6ad4dbf2-d065-4ce2-8116-b91c621d59bc
98c8b37b-54ec-4e4c-ba71-5e5d2ad05882	Intake sprint	TRIGGER_NODE	80	220	Recibe objetivo, capacidad, riesgo y restricciones del sprint.	t	30	0	5	6ad4dbf2-d065-4ce2-8116-b91c621d59bc
308a6a2b-bb59-462c-b9d2-d3fd3c4f74c6	Cierre y proxima accion	AI_NODE	1980	320	Sintetiza el resultado del dia: plan, checklist, busqueda GitLab, paralelo y siguientes pasos.	t	90	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
d8dbf789-c0a2-4564-87b9-feb71cefc3a5	Paralelo: estrategia PR	AI_NODE	1160	420	Subtarea paralela: propone estrategia de branch, commits atomicos y pruebas.	t	90	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
b3c566cf-c89a-4910-8447-98b39f56b8f5	Paralelo: resumen standup	AI_NODE	1160	260	Subtarea paralela: prepara resumen de standup a partir del plan y checklist.	t	90	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
435eb394-b12e-458d-b199-666adde9edc7	Planificador dev con GitLab MCP	AI_NODE	360	160	Revisa el archivo login.java en el repositorio vulnerable-code, haz una nalisis de vulnerabilidades y haz un pull rquest con los cambios sugeridos del fix	t	180	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
6a33ec55-2b87-4268-b116-ecd42ac0dc7b	Normalizar checklist tecnico	CODE_NODE	650	170	Convierte la solicitud y el plan AI en un checklist operativo del dia.	t	45	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
0e2d6ff6-2838-469b-a5ac-63c2377c5649	Gate de riesgo del cambio	DECISION_NODE	900	170	Decide si el dia puede ir por fast-track o requiere aprobacion humana antes de avanzar.	t	30	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
4fff4fc1-c8bd-4d1f-bcbd-26658642fe86	Revision lead opcional	HUMAN_IN_THE_LOOP_NODE	1160	80	Pide aprobacion humana cuando el cambio del dia se marca como riesgoso.	t	3600	0	5	793634ca-41b9-4293-b1c0-30466d56ef9a
28d3f952-31b7-4771-a84c-0a073a76f171	Tool execution: listar proyectos GitLab	INTERNAL_TOOL_NODE	1700	320	Consulta deterministica a tools-execution-service para listar proyectos GitLab relacionados.	t	60	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
1a633e1a-fa18-46be-a514-7ce51f67ce60	Trabajo paralelo del dev	PARALLEL_EXECUTION_NODE	1420	320	Ejecuta en paralelo resumen de standup y estrategia de PR.	t	120	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
6ae905e2-91ea-4024-83bb-21ff1cf79bfe	GitLab MCP lectura y MR	TOOL_NODE	380	360	Herramientas MCP de GitLab adjuntas al planificador AI para lectura, commits en rama y Merge Requests.	t	120	1	5	793634ca-41b9-4293-b1c0-30466d56ef9a
da296b44-8db2-4419-9d90-4df4f41d7ac9	Inicio de jornada	TRIGGER_NODE	80	240	Recibe objetivo del dia, repositorio objetivo, rama y nivel de riesgo.	t	30	0	5	793634ca-41b9-4293-b1c0-30466d56ef9a
29985f95-1461-4e06-85e9-0b4dd0302859	Plantilla Tool Execution	INTERNAL_TOOL_NODE	461	230		t	30	3	5	90819eb9-cf57-44ec-8bd4-0e8b958342f7
a6b3a7f4-43a7-4560-9e1f-89425868247b	Plantilla Trigger	TRIGGER_NODE	73	161		t	30	3	5	90819eb9-cf57-44ec-8bd4-0e8b958342f7
c3bcd2a3-f9ea-4561-adf4-bab2b851ac76	Plantilla AI	AI_NODE	747	431		t	30	3	5	a3a7464c-723f-4b02-a996-9673d64206a7
30349417-c953-49c8-898d-17c735c5513e	Plantilla Tool Execution	INTERNAL_TOOL_NODE	363	420		t	30	3	5	a3a7464c-723f-4b02-a996-9673d64206a7
ea6a2fcb-8970-4dbc-ab3e-2f4c2407c2a2	Plantilla Trigger	TRIGGER_NODE	6	414		t	30	3	5	a3a7464c-723f-4b02-a996-9673d64206a7
278196cd-174b-4d69-9095-c0596846dc45	Analista impacto sin herramientas	AI_NODE	650	180	Analiza impacto, blast radius y preguntas abiertas usando solo estado.	t	120	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
9cd68c8d-fcb9-47b9-a277-fbc7938e192f	Cierre postmortem	AI_NODE	1980	440	Sintetiza postmortem, comunicacion y acciones siguientes.	t	120	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
b8e7f5af-e596-45d4-8cf0-5d6247321c1f	Paralelo: plan remediacion	AI_NODE	1488	662	Subtarea paralela para acciones de remediacion.	t	90	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
8dfed6e6-5643-41b8-94c1-29feba794da1	Paralelo: resumen ejecutivo	AI_NODE	1488	582	Subtarea paralela para resumen ejecutivo.	t	90	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
f0473f2c-c1d0-4249-a349-9164e9987336	Normalizar incidente	CODE_NODE	360	180	Normaliza severidad, duracion y prioridad con reglas locales.	t	45	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
213fe06a-0a56-44b3-9154-0472d7713367	Paralelo: SLA y prioridad	CODE_NODE	1160	590	Calcula SLA y artefactos esperados por severidad.	t	45	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
5e9bd20d-6235-46aa-bfd1-5dc785204b98	Gate severidad incidente	DECISION_NODE	900	180	Rutea incidentes high/critical/sev1/sev2 a aprobacion humana.	t	30	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
2f5db03b-f083-474f-b6a6-20c1606cdc37	Aprobacion comunicacion externa	HUMAN_IN_THE_LOOP_NODE	1160	70	Pide confirmacion humana antes de comunicar externamente incidentes severos.	t	3600	0	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
bde1f363-8547-4fc9-bf58-36b594734ef8	Trabajo paralelo postmortem	PARALLEL_EXECUTION_NODE	1440	440	Ejecuta resumen, remediacion y SLA en paralelo.	t	120	1	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
f561e5c0-c209-409d-bd8f-d83f7a5daa59	Paquete postmortem	TRANSFORMATION_NODE	1814	236	Construye paquete estructurado con campos clave del postmortem.	t	30	0	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
4b85f7b8-93f2-486b-94cf-4fd98f5b5c3a	Intake de incidente	TRIGGER_NODE	80	260	Recibe datos basicos del incidente, impacto, severidad y duracion.	t	30	0	5	b1d419da-2a08-4016-86f9-aa55dbc938cf
53766f69-c148-4b37-a545-afab4dbea276	Plantilla AI	AI_NODE	514	413		t	30	3	5	cfa0a02c-65cc-4e2c-b432-318d52ca8ec8
f1f02568-2968-4ea3-9561-510480b3b97b	Plantilla AI	AI_NODE	514	493		t	30	3	5	cfa0a02c-65cc-4e2c-b432-318d52ca8ec8
4cde9e81-69fc-45a6-9f8c-ea6415f11619	Plantilla Parallel Execution	PARALLEL_EXECUTION_NODE	466	271		t	30	3	5	cfa0a02c-65cc-4e2c-b432-318d52ca8ec8
2a5810cd-646c-4b8c-a405-44374f2e2b15	Plantilla Trigger	TRIGGER_NODE	12	289		t	30	3	5	cfa0a02c-65cc-4e2c-b432-318d52ca8ec8
3720d037-8cbc-453a-b9e8-2ead0291e934	Agente GitLab MCP	AI_NODE	380	160	Nodo AI que debe invocar tools MCP de GitLab para investigar repositorios.	t	120	1	5	e05efcdb-341d-4046-b298-728cecc535f3
9cc9f8a8-99e3-48c1-87ca-7372fc0b6bf6	GitLab MCP tools	TOOL_NODE	390	360	Adjunto MCP del nodo AI con herramientas de lectura de GitLab.	t	60	1	5	e05efcdb-341d-4046-b298-728cecc535f3
01c34838-9163-48cd-8b65-39c816bd040c	Inicio manual	TRIGGER_NODE	80	180	Dispara el flujo de prueba para consultar GitLab con MCP.	t	30	0	0	e05efcdb-341d-4046-b298-728cecc535f3
0c8a11ab-2327-4610-b4e2-fafb3fd64918	Ruta QA listo	AI_NODE	900	300	Cierra la rama QA lista para continuar.	t	90	1	5	e557fb3a-3aa6-460a-a74d-879dc5ea023f
a56ec967-940f-4d4a-83e9-6d7092197f2d	Ruta QA requiere signoff	AI_NODE	900	70	Cierra la rama QA de alto riesgo con recomendacion de signoff.	t	90	1	5	e557fb3a-3aa6-460a-a74d-879dc5ea023f
e35c6ee2-334a-448a-8ebd-bcb58cbb0c6e	Checklist minimo QA	CODE_NODE	650	160	Genera checklist minimo deterministico.	t	45	1	5	e557fb3a-3aa6-460a-a74d-879dc5ea023f
e857fe72-4f84-4119-ba90-1487105b2c13	Gate QA smoke	DECISION_NODE	900	160	Rutea QA de alto riesgo a cierre con signoff.	t	30	1	5	e557fb3a-3aa6-460a-a74d-879dc5ea023f
92616bab-a78a-4f3a-94cb-02c66fea1dfe	Intake QA smoke	TRIGGER_NODE	80	220	Recibe modulo, entorno, cambios y riesgo.	t	30	0	5	e557fb3a-3aa6-460a-a74d-879dc5ea023f
\.


--
-- Data for Name: ai_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.ai_nodes (node_id, model_id, prompt_template, temperature, top_p, max_tokens, frequency_penalty, presence_penalty, output_schema, force_structure, use_tools, use_memory, output_key) FROM stdin;
0c8a11ab-2327-4610-b4e2-fafb3fd64918	00000000-0000-0000-0000-000000000001	Ruta ready: cierra el smoke QA cuando el riesgo es aceptable. Resume checklist, criterio de salida y recomendacion final. No uses herramientas.	20	90	650	0	0	{}	f	f	f	\N
12e74343-7d7e-40dd-bd61-abae5ec20b81	00000000-0000-0000-0000-000000000001	Dime que soy joven	70	90	500	0	0	{}	f	f	f	\N
149ebd8e-d513-4eed-bb60-5c05f68ce50f	00000000-0000-0000-0000-000000000001	Cierra el readiness del release. Resume la ficha, score, decision, aprobacion humana si existe, planes paralelos y siguiente accion concreta. No uses herramientas.	20	90	1000	0	0	{}	f	f	f	\N
278196cd-174b-4d69-9095-c0596846dc45	00000000-0000-0000-0000-000000000001	Actua como incident commander. Usa solo los datos del workflow. Produce analisis de impacto, hipotesis de causa raiz, blast radius, dudas abiertas y acciones inmediatas. No uses herramientas externas.	20	90	1100	0	0	{}	f	f	f	\N
290925c5-dbb8-4f3a-b411-48b0c7ceb3a9	00000000-0000-0000-0000-000000000001	Ruta plan_ok: cierra el plan del sprint cuando la capacidad y el riesgo son aceptables. Resume entregables, buffer, riesgos y siguiente accion. No uses herramientas.	20	90	700	0	0	{}	f	f	f	\N
2b4f599e-613d-4790-8c84-5c3d87024ff1	00000000-0000-0000-0000-000000000001	Genera un plan QA compacto para el release usando solo el estado del workflow. Incluye smoke tests, regresion critica, criterios go/no-go y senales de rollback.	20	90	700	0	0	{}	f	f	f	\N
308a6a2b-bb59-462c-b9d2-d3fd3c4f74c6	00000000-0000-0000-0000-000000000001	Cierra la rutina diaria del desarrollador. Resume el plan, checklist, resultados de GitLab, salida paralela y siguiente accion concreta. Si falta aprobacion humana, dilo explicitamente.	20	90	800	0	0	{}	f	f	f	\N
3720d037-8cbc-453a-b9e8-2ead0291e934	00000000-0000-0000-0000-000000000001	Eres un agente de investigacion de GitLab. Usa las herramientas MCP disponibles para resolver la solicitud del usuario. Primero usa search_repositories cuando necesites ubicar proyectos. Si el usuario da projectPath y filePath, usa get_file_contents para leer el archivo. No crees repositorios, issues, branches ni commits en este workflow de prueba. Responde con: repositorios encontrados, archivos consultados y resumen accionable.	30	90	900	0	0	{}	f	t	f	\N
435eb394-b12e-458d-b199-666adde9edc7	00000000-0000-0000-0000-000000000001	Actuas como copiloto de un desarrollador. Usa GitLab MCP para buscar repositorios, leer archivos y, solo cuando el usuario pida explicitamente hacer cambios o abrir pull request, crear una rama, escribir el cambio y abrir un Merge Request en GitLab. En GitLab, Pull Request equivale a Merge Request. Flujo esperado para cambios de codigo: 1) identifica proyecto, branch base y archivo objetivo; 2) si una ruta falla, intenta corregir typos/capitalizacion y rutas comunes antes de pedir ayuda; por ejemplo logn.java puede ser login.java; 3) lee el archivo con get_file_contents; 4) genera un cambio minimo y coherente; 5) crea una branch con nombre tipo codex/<objetivo-corto>; 6) para archivos existentes usa create_or_update_file con el contenido completo del archivo en esa branch; usa push_files solo para archivos nuevos; 7) si create_or_update_file responde error 502 con texto Cannot read properties of undefined (reading 'map'), no asumas fallo inmediatamente: verifica la branch con get_file_contents y, si el contenido quedo actualizado, continua; 8) abre create_merge_request hacia la branch base con titulo y descripcion que incluyan resumen, archivos cambiados, riesgo y pruebas sugeridas; 9) responde con URL o identificador del MR, branch creada y archivos modificados. No escribas directo a main. Si una tool falla y la verificacion tambien falla, intenta una recuperacion razonable una vez antes de pedir datos al usuario.	20	90	1800	0	0	{}	f	t	f	\N
451e1542-37af-4537-8626-6b49a109fc61	00000000-0000-0000-0000-000000000001	Ruta auto_close: cierra el triage de un bug de bajo riesgo. Resume prioridad, razon, siguiente accion y criterio de cierre. No uses herramientas externas.	20	90	650	0	0	{}	f	f	f	ruta_bug_cierre_rapido.output
ce691213-45b7-40ac-bb89-ab53ed3a9c61	00000000-0000-0000-0000-000000000001	Actua como agente de triage de bugs. Usa solo los datos del estado del workflow: bug_title, severity, area, customer_impact y notes. Calcula priority asi: P1 si severity es critical/high y customer_impact indica yes/true/high/alto; P2 si severity es high/medium o el impacto al cliente es medio; P3 en otro caso. route_hint debe ser needs_review para P1/P2 y auto_close para P3. Responde exactamente con JSON minificado, sin markdown, con estas llaves: priority, route_hint, reason.	20	90	700	0	0	{}	t	f	f	bug.priority
47ca3635-530a-4dab-b971-00054d64d0cc	00000000-0000-0000-0000-000000000001	saludame	70	90	500	0	0	{}	f	f	f	\N
53766f69-c148-4b37-a545-afab4dbea276	00000000-0000-0000-0000-000000000001	saludame	70	90	500	0	0	{}	f	f	f	\N
56b0ce87-afab-4981-a3bf-5b27bcb7f4be	00000000-0000-0000-0000-000000000001	{{inputs.result}} dime que numero es	70	90	500	0	0	{}	f	f	f	\N
7ec38953-8852-46bd-962f-f29c4eb063ef	00000000-0000-0000-0000-000000000001	Disena estrategia de rollback para el release usando solo datos del workflow. Incluye disparadores, responsables, ventana y comunicacion.	20	90	700	0	0	{}	f	f	f	\N
845eeed1-ba41-455f-ab59-3f56a68bd551	00000000-0000-0000-0000-000000000001	Ruta needs_review: cierra el triage de un bug prioritario. Resume impacto, prioridad, evidencia faltante, owner sugerido y recomendacion para revision humana. No uses herramientas externas.	20	90	750	0	0	{}	f	f	f	ruta_bug_requiere_revision.output
8dfed6e6-5643-41b8-94c1-29feba794da1	00000000-0000-0000-0000-000000000001	Genera resumen ejecutivo del incidente para stakeholders. Incluye impacto, estado, riesgo y proxima actualizacion. Usa solo datos del workflow.	20	90	700	0	0	{}	f	f	f	\N
9cd68c8d-fcb9-47b9-a277-fbc7938e192f	00000000-0000-0000-0000-000000000001	Cierra el postmortem. Resume impacto, aprobacion humana si existio, paquetes generados, SLA, acciones y responsables. No uses herramientas.	20	90	1000	0	0	{}	f	f	f	\N
a417b402-3e39-4ed2-bc30-60f1a3f456bd	00000000-0000-0000-0000-000000000001	Ruta trim_scope: cierra el plan de sprint cuando hay poca capacidad o riesgo alto. Propone recorte de alcance, entregables minimos, tradeoffs y primer paso. No uses herramientas.	20	90	750	0	0	{}	f	f	f	\N
a56ec967-940f-4d4a-83e9-6d7092197f2d	00000000-0000-0000-0000-000000000001	Ruta needs_signoff: cierra el smoke QA de alto riesgo. Resume checklist critico, riesgos, evidencia requerida y quien debe aprobar. No uses herramientas.	20	90	750	0	0	{}	f	f	f	\N
b3c566cf-c89a-4910-8447-98b39f56b8f5	00000000-0000-0000-0000-000000000001	Genera un resumen de standup en formato: ayer, hoy, bloqueos. Usa el objetivo del usuario, el plan AI y el checklist tecnico disponibles en el estado.	20	90	500	0	0	{}	f	f	f	\N
b8e7f5af-e596-45d4-8cf0-5d6247321c1f	00000000-0000-0000-0000-000000000001	Genera plan de remediacion y seguimiento. Incluye acciones inmediatas, preventivas, owner sugerido y evidencia necesaria. No uses herramientas.	20	90	800	0	0	{}	f	f	f	\N
c3bcd2a3-f9ea-4561-adf4-bab2b851ac76	00000000-0000-0000-0000-000000000001	{{inputs.tool.plantilla_tool_execution}} dime como se llama el usuario	70	90	500	0	0	{}	f	f	f	\N
d8dbf789-c0a2-4564-87b9-feb71cefc3a5	00000000-0000-0000-0000-000000000001	Propone una estrategia de PR para el dia: nombre de branch sugerido, commits atomicos, pruebas y riesgos. Mantente pragmatico.	20	90	600	0	0	{}	f	f	f	\N
db0976e8-1b9e-4aa8-ba1b-66c46ffa4aa6	00000000-0000-0000-0000-000000000001	despidete	70	90	500	0	0	{}	f	f	f	\N
e93b07d2-fc20-4701-80ce-39da981b1241	00000000-0000-0000-0000-000000000001	Dime que estoy viejo	70	90	500	0	0	{}	f	f	f	\N
f1f02568-2968-4ea3-9561-510480b3b97b	00000000-0000-0000-0000-000000000001	despidete	70	90	500	0	0	{}	f	f	f	\N
fd661496-d87b-4428-a497-c2cbca1dc878	00000000-0000-0000-0000-000000000001	Actua como release manager tecnico. Usa solamente los datos presentes en el workflow; no uses herramientas externas. Entrega: resumen de alcance, riesgos, prerequisitos, dudas abiertas y recomendacion inicial para aprobar o pausar.	20	90	1100	0	0	{}	f	f	f	\N
\.


--
-- Data for Name: code_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.code_nodes (node_id, language, content) FROM stdin;
18456217-8707-40cf-ae7b-95523baffdfe	python	import json\nrisk = str(inputs.get('risk_level') or 'medium').lower()\ntests = str(inputs.get('test_status') or 'unknown').lower()\ntry:\n    coverage = int(inputs.get('coverage_pct') or 0)\nexcept Exception:\n    coverage = 0\nscore = 55\nif risk in ('low', 'minor'):\n    score += 20\nelif risk in ('high', 'critical'):\n    score -= 25\nif tests in ('green', 'passed', 'ok'):\n    score += 20\nelif tests in ('red', 'failed'):\n    score -= 25\nif coverage >= 80:\n    score += 10\nelif coverage < 50:\n    score -= 10\nscore = max(0, min(100, score))\nroute = 'needs_approval' if score < 70 or risk in ('high', 'critical') else 'auto_continue'\nprint(json.dumps({\n    'score': score,\n    'route_hint': route,\n    'risk': risk,\n    'tests': tests,\n    'coverage_pct': coverage,\n    'checks': ['scope definido', 'riesgo evaluado', 'pruebas consideradas', 'rollback requerido']\n}, ensure_ascii=False))
213fe06a-0a56-44b3-9154-0472d7713367	python	import json\nsev = str(inputs.get('severity') or 'medium').lower()\npriority = 'P1' if sev in ('critical', 'sev1') else ('P2' if sev in ('high', 'sev2') else 'P3')\nsla_hours = {'P1': 4, 'P2': 24, 'P3': 72}[priority]\nprint(json.dumps({\n    'priority': priority,\n    'sla_hours': sla_hours,\n    'owners': ['incident-commander', 'service-owner', 'qa-lead'],\n    'artifacts': ['timeline', 'root-cause', 'action-items', 'customer-impact']\n}, ensure_ascii=False))
6a33ec55-2b87-4268-b116-ecd42ac0dc7b	python	import json\nquery = inputs.get('query') or inputs.get('task_goal') or 'trabajo del dia'\nrisk = inputs.get('risk_level') or 'low'\nplan = inputs.get('llm.435eb394-b12e-458d-b199-666adde9edc7.output') or ''\nchecklist = {\n    'focus': query,\n    'risk_level': risk,\n    'daily_steps': [\n        'sincronizar rama local',\n        'revisar issues y contexto del repo',\n        'hacer cambio pequeno y verificable',\n        'correr pruebas relevantes',\n        'preparar resumen para standup o PR'\n    ],\n    'planner_summary_chars': len(str(plan)),\n}\nprint(json.dumps(checklist, ensure_ascii=False))\n
cb090ab0-b34e-4b74-af92-eb6fd9776cf1	python	import json\nrisk = str(inputs.get('risk_level') or 'medium').lower()\ntry:\n    capacity = int(inputs.get('capacity_points') or 0)\nexcept Exception:\n    capacity = 0\nroute = 'trim_scope' if capacity < 20 or risk in ('high','critical') else 'plan_ok'\nprint(json.dumps({'capacity_points': capacity, 'risk': risk, 'route_hint': route, 'recommended_buffer_pct': 30 if route == 'trim_scope' else 15}, ensure_ascii=False))
e35c6ee2-334a-448a-8ebd-bcb58cbb0c6e	python	import json\nmodule = inputs.get('module') or 'modulo'\nrisk = str(inputs.get('risk_level') or 'medium').lower()\nitems = [f'abrir {module}', 'validar login/sesion', 'validar flujo principal', 'validar errores visibles']\nif risk in ('high','critical'):\n    items.append('validar rollback o feature flag')\nprint(json.dumps({'module': module, 'risk': risk, 'items': items, 'route_hint': 'needs_signoff' if risk in ('high','critical') else 'ready'}, ensure_ascii=False))
e4e48ded-c40d-4af4-bef0-dd69959fc7e2	python	import json\nowner = inputs.get('owner') or 'release-owner'\nrelease = inputs.get('release_name') or 'release'\nprint(json.dumps({\n    'channels': ['standup', 'release-notes', 'support-brief'],\n    'owner': owner,\n    'message': f'Release {release}: compartir estado, riesgo, pruebas y ventana de rollback.',\n    'cadence': 'antes de deploy, durante ventana, cierre post-deploy'\n}, ensure_ascii=False))
f0473f2c-c1d0-4249-a349-9164e9987336	python	import json\nsev = str(inputs.get('severity') or 'medium').lower()\nminutes = inputs.get('duration_minutes') or 0\ntry:\n    minutes = int(minutes)\nexcept Exception:\n    minutes = 0\npriority = 'P1' if sev in ('critical', 'sev1') or minutes >= 120 else ('P2' if sev in ('high', 'sev2') or minutes >= 45 else 'P3')\nprint(json.dumps({\n    'severity': sev,\n    'duration_minutes': minutes,\n    'priority': priority,\n    'requires_external_comms': priority in ('P1', 'P2'),\n    'timeline_needed': True\n}, ensure_ascii=False))
f077faa4-2643-46d4-beb2-3a9f101fac51	python	n = 0\nfor _ in range(37):\n    n += 1\nresult = n
f7b5b62f-30af-4ff1-896e-b00c9b3ace73	python	n = 0\nfor _ in range(110):\n    n += 1\nresult = n
\.


--
-- Data for Name: decision_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.decision_nodes (node_id, expression, mode) FROM stdin;
0e2d6ff6-2838-469b-a5ac-63c2377c5649	#state['risk_level'] == 'high' ? 'requires_review' : 'fast_track'	RULE
29c78706-1cf0-48b9-8877-a1a065d2eba2	((#state['capacity_points'] != null && T(Integer).parseInt(#state['capacity_points'].toString()) < 20) || (#state['risk_level'] != null && #state['risk_level'].toString().toLowerCase() == 'high')) ? 'trim_scope' : 'plan_ok'	RULE
5e9bd20d-6235-46aa-bfd1-5dc785204b98	({'high','critical','sev1','sev2'}.contains(#state['severity'] == null ? '' : #state['severity'].toString().toLowerCase())) ? 'needs_approval' : 'auto_continue'	RULE
83e652b1-e4b9-4a97-a772-f4b505fa3e84	(#state['bug.priority'] == null ? '' : #state['bug.priority'].toString()).contains('needs_review') ? 'needs_review' : 'auto_close'	RULE
e857fe72-4f84-4119-ba90-1487105b2c13	({'high','critical'}.contains(#state['risk_level'] == null ? '' : #state['risk_level'].toString().toLowerCase())) ? 'needs_signoff' : 'ready'	RULE
ea3b7ce6-a15b-4ae2-905a-acc0ce0cec4a	({'high','critical'}.contains(#state['risk_level'] == null ? '' : #state['risk_level'].toString().toLowerCase())) ? 'needs_approval' : 'auto_continue'	RULE
f681f6e1-4798-4e2c-966e-353a64dc466d	input.approved == true	BOOLEAN
\.


--
-- Data for Name: human_in_the_loop_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.human_in_the_loop_nodes (node_id, user_prompt, answer_type, answer_options, timeout_sec, timeout_action, default_answer, assigned_role, assigned_user_id, save_response) FROM stdin;
2f5db03b-f083-474f-b6a6-20c1606cdc37	Incidente {{incident_id}} en {{service}} con severidad {{severity}}. Confirma si se habilita comunicacion externa y postmortem formal.	COMFRIMATION	{"acceptLabel":"Aceptar","rejectLabel":"Rechazar"}	3600	STOP	{"approved":false}	reviewer	\N	t
4fff4fc1-c8bd-4d1f-bcbd-26658642fe86	Riesgo detectado: {{risk_level}}. Objetivo: {{task_goal}}. Revisa el plan y confirma si el desarrollador puede continuar.	COMFRIMATION	{"acceptLabel":"Aprobar continuidad","rejectLabel":"Pausar"}	3600	STOP	{"approved":false}	tech-lead	\N	t
64145b32-ab6c-4fb8-8bfb-d8b22add2b38	Release {{release_name}} marcado como {{risk_level}}. Revisa score, alcance y rollback. Confirma si continua.	COMFRIMATION	{"acceptLabel":"Aceptar","rejectLabel":"Rechazar"}	3600	STOP	{"approved":false}	reviewer	\N	t
\.


--
-- Data for Name: internal_tool_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.internal_tool_nodes (node_id, application, tool_name, input_mapping, output_mapping, output_key) FROM stdin;
28d3f952-31b7-4771-a84c-0a073a76f171	GITLAB	list_projects	{"search":"query"}	{}	gitlab.projects
29985f95-1461-4e06-85e9-0b4dd0302859	MICROSOFT_GRAPH	get_me	{}	{}	tool.plantilla_tool_execution
30349417-c953-49c8-898d-17c735c5513e	MICROSOFT_GRAPH	get_me	{}	{}	tool.plantilla_tool_execution
\.


--
-- Data for Name: parallel_execution_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.parallel_execution_nodes (node_id, execution_nodes) FROM stdin;
148846e9-0cbc-4592-99c4-88553ef98dbc	["47ca3635-530a-4dab-b971-00054d64d0cc","db0976e8-1b9e-4aa8-ba1b-66c46ffa4aa6"]
1a633e1a-fa18-46be-a514-7ce51f67ce60	["b3c566cf-c89a-4910-8447-98b39f56b8f5","d8dbf789-c0a2-4564-87b9-feb71cefc3a5"]
4cde9e81-69fc-45a6-9f8c-ea6415f11619	["53766f69-c148-4b37-a545-afab4dbea276","f1f02568-2968-4ea3-9561-510480b3b97b"]
a92559c2-1988-4bd1-b736-88bae3779879	["2b4f599e-613d-4790-8c84-5c3d87024ff1","7ec38953-8852-46bd-962f-f29c4eb063ef"]
bde1f363-8547-4fc9-bf58-36b594734ef8	["8dfed6e6-5643-41b8-94c1-29feba794da1","b8e7f5af-e596-45d4-8cf0-5d6247321c1f"]
\.


--
-- Data for Name: rag_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.rag_nodes (node_id, top_k, similarity_treshold, reranker, chunk_overlap, scope_permissions) FROM stdin;
\.


--
-- Data for Name: tool_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.tool_nodes (node_id, server_ids, tool_names_by_server, model, instructions, output_key) FROM stdin;
6ae905e2-91ea-4024-83bb-21ff1cf79bfe	["ef5179a9-7e03-45ff-b8e0-302a2ef86165"]	{"ef5179a9-7e03-45ff-b8e0-302a2ef86165":["search_repositories","get_file_contents","create_branch","create_or_update_file","push_files","create_merge_request"]}		Usa search_repositories y get_file_contents para investigar. Cuando el usuario pida cambios de codigo o Pull Request/Merge Request, usa create_branch, create_or_update_file para archivos existentes y create_merge_request. Usa push_files solo para archivos nuevos. Si create_or_update_file devuelve 502 por Cannot read properties of undefined (reading 'map'), verifica con get_file_contents en la branch antes de considerarlo fallo. No escribas directo a main.	gitlab.mcp.result
9cc9f8a8-99e3-48c1-87ca-7372fc0b6bf6	["ef5179a9-7e03-45ff-b8e0-302a2ef86165"]	{"ef5179a9-7e03-45ff-b8e0-302a2ef86165":["search_repositories","get_file_contents","create_repository"]}		Tools GitLab de solo lectura habilitadas para este AI node: search_repositories y get_file_contents. Usalas como MCP tools cuando la pregunta requiera informacion del repositorio.	gitlab_mcp.result
\.


--
-- Data for Name: transformation_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.transformation_nodes (node_id, transformation_type, expression, input_schema, output_schema) FROM stdin;
f561e5c0-c209-409d-bd8f-d83f7a5daa59	MAP_FIELDS	{'incident_id': #inputs['incident_id'], 'service': #inputs['service'], 'severity': #inputs['severity'], 'impact': #inputs['impact'], 'normalized': #inputs['incident.normalized'], 'sla': #inputs['incident.sla']}	{"incident_id":"incident_id","service":"service","severity":"severity","impact":"impact","normalized":"incident.normalized","sla":"incident.sla"}	{"type":"object"}
f5f87433-3367-4209-ba81-56bf598e5672	MAP_FIELDS	{'release': #inputs['release_name'], 'owner': #inputs['owner'], 'scope': #inputs['scope'], 'risk': #inputs['risk_level'], 'score': #inputs['release.score'], 'rollback_window': #inputs['rollback_window']}	{"release":"release_name","owner":"owner","scope":"scope","risk":"risk_level","score":"release.score","rollback":"rollback_window"}	{"type":"object"}
\.


--
-- Data for Name: trigger_nodes; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.trigger_nodes (node_id, trigger_type, config) FROM stdin;
01c34838-9163-48cd-8b65-39c816bd040c	MANUAL	{"inputHint":"query, projectPath, filePath"}
1da1d429-3d06-488b-9e8d-f1c713587bb8	MANUAL	{}
2a5810cd-646c-4b8c-a405-44374f2e2b15	MANUAL	{}
4b85f7b8-93f2-486b-94cf-4fd98f5b5c3a	MANUAL	{"expectedInputs":["incident_id","service","severity","duration_minutes","impact","detected_by","summary"]}
82d4de8d-fdd7-49a5-af11-9aa4e838316b	MANUAL	{}
8506c3d9-89a5-4d36-9e1c-50735022a23d	MANUAL	{}
8af75f65-acd1-42c3-8bde-d0c027461a81	MANUAL	{"expectedInputs":["release_name","scope","risk_level","test_status","coverage_pct","owner","rollback_window","notes"]}
92616bab-a78a-4f3a-94cb-02c66fea1dfe	MANUAL	{"expectedInputs":["module","environment","change_summary","risk_level"]}
98c8b37b-54ec-4e4c-ba71-5e5d2ad05882	MANUAL	{"expectedInputs":["sprint_goal","capacity_points","risk_level","constraints"]}
a6b3a7f4-43a7-4560-9e1f-89425868247b	MANUAL	{}
ada418c8-2049-47cd-b69c-38398dda165f	MANUAL	{"expectedInputs":["bug_title","severity","area","customer_impact","notes"]}
da296b44-8db2-4419-9d90-4df4f41d7ac9	MANUAL	{"expectedInputs":["query","project_id","branch","risk_level","task_goal"]}
ea6a2fcb-8970-4dbc-ab3e-2f4c2407c2a2	MANUAL	{}
\.


--
-- PostgreSQL database dump complete
--

\unrestrict 3aZfmNqgCeO44D4ihvdvVyeRmeazupdUnc3NI9vWYtpwuG4ffkAMolHEvy3bi5r

