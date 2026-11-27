-- =====================================================================
-- Datos de prueba
-- =====================================================================

-- 1) EMPRESA
INSERT INTO public.empresa (id, descripcion, eliminado, nombre) VALUES
                                                                    (1, 'Entidad bancaria regional', false, 'Banco del Litoral'),
                                                                    (2, 'Empresa de telecomunicaciones', false, 'Telecom Santa Fe')
    ON CONFLICT DO NOTHING;

-- 2) COMPETENCIA
INSERT INTO public.competencia (id, descripcion, eliminado, nombre) VALUES
                                                                        (1, 'Capacidad de colaborar con otros para lograr objetivos comunes', false, 'Trabajo en equipo'),
                                                                        (2, 'Capacidad de guiar e inspirar a otros', false, 'Liderazgo'),
                                                                        (3, 'Foco en el cumplimiento de metas y objetivos', false, 'Orientación a resultados')
    ON CONFLICT DO NOTHING;

-- 3) FACTOR (depende de competencia)
INSERT INTO public.factor (id, descripcion, eliminado, nombre, nro_orden, competencia_id) VALUES
                                                                                              (1, 'Colaboración con pares', false, 'Cooperación', 1, 1),
                                                                                              (2, 'Manejo de desacuerdos', false, 'Resolución de conflictos', 2, 1),
                                                                                              (3, 'Capacidad de delegar tareas', false, 'Delegación', 1, 2),
                                                                                              (4, 'Motivación del equipo', false, 'Motivación', 2, 2),
                                                                                              (5, 'Cumplimiento de plazos', false, 'Cumplimiento de plazos', 1, 3),
                                                                                              (6, 'Mejora de procesos', false, 'Mejora continua', 2, 3)
    ON CONFLICT DO NOTHING;

-- 4) PREGUNTA (depende de factor)
INSERT INTO public.pregunta (id, descripcion, eliminado, enunciado, nombre, factor_id) VALUES
                                                                                           (1, 'Evalúa cooperación', false, 'Un compañero necesita ayuda con su tarea y usted está ocupado. ¿Qué hace?', 'Ayuda a un compañero', 1),
                                                                                           (2, 'Evalúa gestión de conflictos', false, 'Dos miembros del equipo discuten sobre cómo resolver un problema. ¿Cómo actúa?', 'Conflicto en el equipo', 2),
                                                                                           (3, 'Evalúa delegación', false, 'Tiene una carga de trabajo excesiva. ¿Cómo la gestiona?', 'Sobrecarga de trabajo', 3),
                                                                                           (4, 'Evalúa motivación', false, 'El equipo está desmotivado tras un mal resultado. ¿Qué hace?', 'Equipo desmotivado', 4),
                                                                                           (5, 'Evalúa cumplimiento', false, 'Se acerca una fecha de entrega y faltan tareas. ¿Qué hace?', 'Fecha de entrega ajustada', 5),
                                                                                           (6, 'Evalúa mejora continua', false, 'Detecta un proceso ineficiente en su área. ¿Cómo procede?', 'Proceso ineficiente', 6)
    ON CONFLICT DO NOTHING;

-- 5) OPCION (depende de pregunta): 3 opciones por pregunta, ponderación 2/6/10
INSERT INTO public.opcion (id, descripcion, orden_visualizacion, ponderacion, pregunta_id) VALUES
                                                                                               (1, 'Le indica que consulte con otra persona', 1, 2, 1),
                                                                                               (2, 'Ayuda cuando termina sus propias tareas', 2, 6, 1),
                                                                                               (3, 'Interrumpe lo que hace y colabora de inmediato', 3, 10, 1),
                                                                                               (4, 'Evita involucrarse', 1, 2, 2),
                                                                                               (5, 'Pide a un superior que intervenga', 2, 6, 2),
                                                                                               (6, 'Media y busca una solución consensuada', 3, 10, 2),
                                                                                               (7, 'Hace todo por sí mismo', 1, 2, 3),
                                                                                               (8, 'Delega algunas tareas sin seguimiento', 2, 6, 3),
                                                                                               (9, 'Delega según capacidades y hace seguimiento', 3, 10, 3),
                                                                                               (10, 'Espera que se recuperen solos', 1, 2, 4),
                                                                                               (11, 'Señala los errores cometidos', 2, 6, 4),
                                                                                               (12, 'Reconoce los logros y plantea nuevos objetivos', 3, 10, 4),
                                                                                               (13, 'Espera instrucciones', 1, 2, 5),
                                                                                               (14, 'Trabaja horas extra sin avisar', 2, 6, 5),
                                                                                               (15, 'Prioriza tareas y comunica el estado', 3, 10, 5),
                                                                                               (16, 'Lo ignora', 1, 2, 6),
                                                                                               (17, 'Lo comenta con sus compañeros', 2, 6, 6),
                                                                                               (18, 'Propone una mejora fundamentada', 3, 10, 6)
    ON CONFLICT DO NOTHING;

-- 6) PUESTO (depende de empresa)
INSERT INTO public.puesto (id, descripcion, eliminado, nombre, empresa_id) VALUES
                                                                               (1, 'Atención y asesoramiento a clientes', false, 'Ejecutivo de cuentas', 1),
                                                                               (2, 'Gestión de sucursal', false, 'Gerente de sucursal', 1),
                                                                               (3, 'Soporte técnico de nivel 1', false, 'Analista de soporte', 2)
    ON CONFLICT DO NOTHING;

-- 7) PUESTO_COMPETENCIA (PK compuesta competencia_id + puesto_id; puntaje 0-10)
INSERT INTO public.puesto_competencia (puntaje_minimo, competencia_id, puesto_id) VALUES
                                                                                      (6, 1, 1), (5, 3, 1),
                                                                                      (7, 1, 2), (8, 2, 2), (7, 3, 2),
                                                                                      (6, 1, 3), (6, 3, 3)
    ON CONFLICT DO NOTHING;

-- 8) CONSULTOR
INSERT INTO public.consultor (id, apellido, email, nombre, "password", rol, usuario_id_ldap) VALUES
                                                                                                 (1, 'González', 'mgonzalez@capitalhumano.com', 'Mariana', 'Pass1234', 'ADMIN', 'MGONZALEZ'),
                                                                                                 (2, 'Pérez', 'jperez@capitalhumano.com', 'Juan', 'Pass5678', 'CONSULTOR', 'JPEREZ')
    ON CONFLICT DO NOTHING;

-- 9) CONFIGURACION_GENERAL
INSERT INTO public.configuracion_general (id, cant_max_accesos, cant_preguntas_por_bloque, fecha_vigencia_desde, fecha_vigencia_hasta, instrucciones_cuestionario, tiempo_max_activo_minutos, tiempo_max_en_proceso_minutos) VALUES
    (1, 3, 3, '2026-01-01 00:00:00', NULL, 'Lea cada pregunta con atención y seleccione la opción que mejor refleje su accionar. No hay respuestas correctas o incorrectas.', 10080, 60)
    ON CONFLICT DO NOTHING;

-- 10) CANDIDATO
INSERT INTO public.candidato (id, apellido, eliminado, email, escolaridad, fecha_nacimiento, genero, nacionalidad, nombre, nro_doc, tipo_doc) VALUES
                                                                                                                                                  (1, 'Fernández', false, 'mfernandez@mail.com', 'Universitario completo', '1995-04-12', 'Femenino', 'Argentina', 'María', '38123456', 'DNI'),
                                                                                                                                                  (2, 'Rossi', false, 'srossi@mail.com', 'Terciario completo', '1990-09-30', 'Masculino', 'Argentina', 'Sergio', '35987654', 'DNI'),
                                                                                                                                                  (3, 'Martínez', false, 'cmartinez@mail.com', 'Secundario completo', '1998-01-22', 'Femenino', 'Uruguaya', 'Camila', '40555123', 'DNI')
    ON CONFLICT DO NOTHING;

-- 11) EVALUACION (depende de consultor y puesto)
INSERT INTO public.evaluacion (id, fecha_creacion, consultor_id, puesto_id) VALUES
                                                                                (1, '2026-11-02 09:00:00', 1, 1),
                                                                                (2, '2026-11-10 10:30:00', 2, 3)
    ON CONFLICT DO NOTHING;

-- 12) CUESTIONARIO (depende de candidato, configuracion_general y evaluacion)
INSERT INTO public.cuestionario (id, cant_accesos, clave_ingreso, estado, fecha_creacion, fecha_hora_finalizacion, fecha_primer_ingreso, fecha_ultimo_ingreso, puntaje_obtenido, candidato_id, configuracion_id, evaluacion_id) VALUES
                                                                                                                                                                                                                                    (1, 1, 'AB12CD34', 'COMPLETO', '2026-11-02 09:05:00', '2026-11-03 11:20:00', '2026-11-03 10:50:00', '2026-11-03 10:50:00', 8.00, 1, 1, 1),
                                                                                                                                                                                                                                    (2, 1, 'EF56GH78', 'EN_PROCESO', '2026-11-02 09:06:00', NULL, '2026-11-25 15:00:00', '2026-11-25 15:00:00', NULL, 2, 1, 1),
                                                                                                                                                                                                                                    (3, 0, 'JK90LM12', 'ACTIVO', '2026-11-10 10:35:00', NULL, NULL, NULL, NULL, 3, 1, 2)
    ON CONFLICT DO NOTHING;

-- 13) BLOQUE_PREGUNTAS (depende de cuestionario)
INSERT INTO public.bloque_preguntas (id, completado, numero_bloque, cuestionario_id) VALUES
                                                                                         (1, true, 1, 1),
                                                                                         (2, true, 2, 1),
                                                                                         (3, false, 1, 2),
                                                                                         (4, false, 2, 2)
    ON CONFLICT DO NOTHING;

-- 14) BLOQUE_PREGUNTA (PK compuesta bloque_id + orden)
INSERT INTO public.bloque_pregunta (bloque_id, pregunta_id, orden) VALUES
                                                                       (1, 1, 0), (1, 2, 1), (1, 3, 2),
                                                                       (2, 4, 0), (2, 5, 1), (2, 6, 2),
                                                                       (3, 1, 0), (3, 2, 1), (3, 3, 2),
                                                                       (4, 4, 0), (4, 5, 1), (4, 6, 2)
    ON CONFLICT DO NOTHING;

-- 15) RESPUESTA (id sin IDENTITY: se asigna manualmente)
INSERT INTO public.respuesta (id, fecha_hora_respuesta, cuestionario_id, opcion_elegida_id, pregunta_id) VALUES
                                                                                                             (1, '2026-11-03 10:52:00', 1, 3, 1),
                                                                                                             (2, '2026-11-03 10:55:00', 1, 5, 2),
                                                                                                             (3, '2026-11-03 10:58:00', 1, 8, 3),
                                                                                                             (4, '2026-11-03 11:05:00', 1, 12, 4),
                                                                                                             (5, '2026-11-03 11:10:00', 1, 15, 5),
                                                                                                             (6, '2026-11-03 11:18:00', 1, 17, 6),
                                                                                                             (7, '2026-11-25 15:03:00', 2, 2, 1),
                                                                                                             (8, '2026-11-25 15:06:00', 2, 4, 2)
    ON CONFLICT DO NOTHING;

-- 16) RESULTADO_COMPETENCIA (cuestionario 1 completo)
INSERT INTO public.resultado_competencia (id, puntaje, competencia_id, cuestionario_id) VALUES
                                                                                            (1, 8.00, 1, 1),
                                                                                            (2, 8.00, 2, 1),
                                                                                            (3, 8.00, 3, 1)
    ON CONFLICT DO NOTHING;

-- 17) RESULTADO_FACTOR (depende de resultado_competencia y factor)
INSERT INTO public.resultado_factor (id, puntaje, factor_id, resultado_competencia_id) VALUES
                                                                                           (1, 10.00, 1, 1),
                                                                                           (2, 6.00, 2, 1),
                                                                                           (3, 6.00, 3, 2),
                                                                                           (4, 10.00, 4, 2),
                                                                                           (5, 10.00, 5, 3),
                                                                                           (6, 6.00, 6, 3)
    ON CONFLICT DO NOTHING;

-- 18) AUDITORIA
INSERT INTO public.auditoria (id, codigo_entidad_afectada, entidad_afectada, fecha_hora, operacion, usuario_id_ldap) VALUES
                                                                                                                         (1, 1, 'PUESTO', '2026-10-20 09:00:00', 'ALTA', 'lgomez'),
                                                                                                                         (2, 1, 'COMPETENCIA', '2026-10-20 09:10:00', 'ALTA', 'lgomez'),
                                                                                                                         (3, 1, 'FACTOR', '2026-10-20 09:20:00', 'ALTA', 'lgomez'),
                                                                                                                         (4, 1, 'PREGUNTA', '2026-10-20 09:30:00', 'ALTA', 'jperez'),
                                                                                                                         (5, 1, 'PREGUNTA', '2026-10-21 14:00:00', 'MODIFICACION', 'jperez')
    ON CONFLICT DO NOTHING;

-- =====================================================================
-- Sincronización de secuencias IDENTITY
-- (porque respuesta, resultado_competencia y resultado_factor no tienen secuencia)
-- =====================================================================
SELECT setval(pg_get_serial_sequence('public.auditoria', 'id'), COALESCE(MAX(id), 1)) FROM public.auditoria;
SELECT setval(pg_get_serial_sequence('public.candidato', 'id'), COALESCE(MAX(id), 1)) FROM public.candidato;
SELECT setval(pg_get_serial_sequence('public.competencia', 'id'), COALESCE(MAX(id), 1)) FROM public.competencia;
SELECT setval(pg_get_serial_sequence('public.configuracion_general', 'id'), COALESCE(MAX(id), 1)) FROM public.configuracion_general;
SELECT setval(pg_get_serial_sequence('public.consultor', 'id'), COALESCE(MAX(id), 1)) FROM public.consultor;
SELECT setval(pg_get_serial_sequence('public.empresa', 'id'), COALESCE(MAX(id), 1)) FROM public.empresa;
SELECT setval(pg_get_serial_sequence('public.factor', 'id'), COALESCE(MAX(id), 1)) FROM public.factor;
SELECT setval(pg_get_serial_sequence('public.pregunta', 'id'), COALESCE(MAX(id), 1)) FROM public.pregunta;
SELECT setval(pg_get_serial_sequence('public.puesto', 'id'), COALESCE(MAX(id), 1)) FROM public.puesto;
SELECT setval(pg_get_serial_sequence('public.evaluacion', 'id'), COALESCE(MAX(id), 1)) FROM public.evaluacion;
SELECT setval(pg_get_serial_sequence('public.opcion', 'id'), COALESCE(MAX(id), 1)) FROM public.opcion;
SELECT setval(pg_get_serial_sequence('public.cuestionario', 'id'), COALESCE(MAX(id), 1)) FROM public.cuestionario;
SELECT setval(pg_get_serial_sequence('public.bloque_preguntas', 'id'), COALESCE(MAX(id), 1)) FROM public.bloque_preguntas;