-- Prueba de las operaciones de recetas. Todo pasa por api_medica, igual que en
-- producción. Termina en rollback: no deja datos en la base.
begin;
insert into public.pacientes(id,nombre,apellido_paterno,ci,email,celular,fecha_nacimiento)
values ('__rec_a','Ana','Receta','99910001','rec-a@example.com','70000000','2000-01-01'),
       ('__rec_b','Otro','Receta','99910002','rec-b@example.com','70000000','2000-01-01');
create temp table __rec_ids(clave text primary key, valor text);
grant all on __rec_ids to service_role;

set local role authenticated;
do $$ begin
    begin
        perform count(*) from public.recetas;
        raise exception 'FALLO: lectura directa de recetas';
    exception when insufficient_privilege then null; end;
    begin
        perform count(*) from public.medicamentos;
        raise exception 'FALLO: lectura directa de medicamentos';
    exception when insufficient_privilege then null; end;
    begin
        perform public.guardar_receta('{}'::jsonb);
        raise exception 'FALLO: llamada directa a guardar_receta';
    exception when insufficient_privilege then null; end;
    begin
        perform public.cambiar_estado_receta('x','ACTIVA');
        raise exception 'FALLO: llamada directa a cambiar_estado_receta';
    exception when insufficient_privilege then null; end;
end; $$;

set local role service_role;
do $$
declare
    medico jsonb := '{"uid":"medico-real","rol":"MEDICO","activo":true}';
    otro_medico jsonb := '{"uid":"medico-dos","rol":"MEDICO","activo":true}';
    paciente jsonb := '{"uid":"paciente","rol":"PACIENTE","activo":true,"paciente_id":"__rec_a"}';
    ajeno jsonb := '{"uid":"paciente-b","rol":"PACIENTE","activo":true,"paciente_id":"__rec_b"}';
    hoy date := (now() at time zone 'America/La_Paz')::date;
    tipo_tableta text; tipo_gotas text;
    receta jsonb; datos jsonb; recetas jsonb; item jsonb; id_receta text; id_futura text;
begin
    datos := public.api_medica('datos_medicos', medico, '{}');
    select t.valor->>'id' into tipo_tableta
        from jsonb_array_elements(datos->'tipos_medicamento') as t(valor) where t.valor->>'nombre' = 'Tableta';
    select t.valor->>'id' into tipo_gotas
        from jsonb_array_elements(datos->'tipos_medicamento') as t(valor) where t.valor->>'nombre' = 'Gotas';
    if tipo_tableta is null or tipo_gotas is null then
        raise exception 'FALLO: no se sembraron los tipos de medicamento';
    end if;

    -- Solo el médico crea medicamentos, y el mismo nombre y tipo no se duplica.
    begin
        perform public.api_medica('guardar_medicamento', paciente, jsonb_build_object('p_medicamento',
            jsonb_build_object('id','__med_tab','tipo_id',tipo_tableta,'nombre','Paracetamol')));
        raise exception 'FALLO: el paciente creó un medicamento';
    exception when insufficient_privilege then null; end;
    perform public.api_medica('guardar_medicamento', medico, jsonb_build_object('p_medicamento',
        jsonb_build_object('id','__med_tab','tipo_id',tipo_tableta,'nombre','Paracetamol')));
    perform public.api_medica('guardar_medicamento', medico, jsonb_build_object('p_medicamento',
        jsonb_build_object('id','__med_dup','tipo_id',tipo_tableta,'nombre','  paracetamol  ')));
    datos := public.api_medica('guardar_medicamento', medico, jsonb_build_object('p_medicamento',
        jsonb_build_object('id','__med_got','tipo_id',tipo_gotas,'nombre','Suero fisiológico')));
    if (select count(*) from jsonb_array_elements(datos->'medicamentos') as m(valor)
        where m.valor->>'nombre' ilike 'paracetamol') <> 1 then
        raise exception 'FALLO: se duplicó el medicamento pese al índice único';
    end if;
    begin
        perform public.api_medica('guardar_medicamento', medico, jsonb_build_object('p_medicamento',
            jsonb_build_object('tipo_id','__tipo_inexistente','nombre','Fantasma')));
        raise exception 'FALLO: medicamento con un tipo inexistente';
    exception when invalid_parameter_value then null; end;

    receta := jsonb_build_object(
        'paciente_id','__rec_a', 'fecha', hoy::text, 'notas','  Tomar con abundante agua  ',
        'items', jsonb_build_array(
            jsonb_build_object('medicamento_id','__med_tab','concentracion','500','cantidad','2',
                'fecha_inicio', hoy::text, 'fecha_fin', (hoy + 6)::text,
                'horas', jsonb_build_array('20:00','08:00','08:00'), 'notas','Después de comer'),
            jsonb_build_object('medicamento_id','__med_got','cantidad','3',
                'fecha_inicio', (hoy + 1)::text, 'fecha_fin', (hoy + 10)::text,
                'horas', jsonb_build_array(jsonb_build_object('hora','09:00')))));

    begin
        perform public.api_medica('guardar_receta', paciente, jsonb_build_object('p_receta', receta));
        raise exception 'FALLO: el paciente recetó';
    exception when insufficient_privilege then null; end;

    datos := public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta', receta));
    recetas := datos->'recetas';
    if jsonb_array_length(recetas) <> 1 then raise exception 'FALLO: no se guardó la receta'; end if;
    id_receta := recetas->0->>'id';
    insert into __rec_ids values ('receta', id_receta);
    if recetas->0->>'medico_uid' <> 'medico-real' or recetas->0->>'estado' <> 'ACTIVA'
        or recetas->0->>'notas' <> 'Tomar con abundante agua' then
        raise exception 'FALLO: autor, estado o notas de la receta';
    end if;
    if jsonb_array_length(recetas->0->'items') <> 2 then
        raise exception 'FALLO: no se guardaron los dos medicamentos';
    end if;

    -- El horario repetido no se duplica y vuelve ordenado.
    select i.valor into item from jsonb_array_elements(recetas->0->'items') as i(valor)
        where i.valor->>'medicamento_id' = '__med_tab';
    if jsonb_array_length(item->'horas') <> 2
        or item->'horas'->0->>'hora' <> '08:00' or item->'horas'->1->>'hora' <> '20:00' then
        raise exception 'FALLO: horarios duplicados o desordenados';
    end if;
    -- La concentración queda nula donde el tipo no la lleva.
    select i.valor into item from jsonb_array_elements(recetas->0->'items') as i(valor)
        where i.valor->>'medicamento_id' = '__med_got';
    if item->>'concentracion' is not null then
        raise exception 'FALLO: se guardó concentración en un tipo que no la lleva';
    end if;

    -- Cada paciente ve solo lo suyo; el catálogo llega a todos.
    if jsonb_array_length((public.api_medica('datos_medicos', paciente, '{}'))->'recetas') <> 1 then
        raise exception 'FALLO: el paciente no ve su receta';
    end if;
    if jsonb_array_length((public.api_medica('datos_medicos', ajeno, '{}'))->'recetas') <> 0 then
        raise exception 'FALLO: un paciente vio la receta de otro';
    end if;
    if jsonb_array_length((public.api_medica('datos_medicos', paciente, '{}'))->'tipos_medicamento') < 12 then
        raise exception 'FALLO: el catálogo de tipos no llega al paciente';
    end if;

    -- Validaciones de contenido.
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items','[]'::jsonb)));
        raise exception 'FALLO: receta sin medicamentos';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_got','concentracion','5','cantidad','1',
                    'fecha_inicio',hoy::text,'fecha_fin',(hoy+1)::text,'horas',jsonb_build_array('08:00'))))));
        raise exception 'FALLO: concentración en un tipo que no la lleva';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_tab','cantidad','1',
                    'fecha_inicio',hoy::text,'fecha_fin',(hoy+1)::text,'horas',jsonb_build_array('08:00'))))));
        raise exception 'FALLO: falta la concentración obligatoria';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_tab','concentracion','500','cantidad','1',
                    'fecha_inicio',hoy::text,'fecha_fin',(hoy+1)::text,'horas','[]'::jsonb)))));
        raise exception 'FALLO: medicamento sin horarios';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_tab','concentracion','500','cantidad','1',
                    'fecha_inicio',hoy::text,'fecha_fin',(hoy-1)::text,'horas',jsonb_build_array('08:00'))))));
        raise exception 'FALLO: fecha de fin anterior a la de inicio';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_tab','concentracion','500','cantidad','1',
                    'fecha_inicio',(hoy-9)::text,'fecha_fin',(hoy-3)::text,'horas',jsonb_build_array('08:00'))))));
        raise exception 'FALLO: tratamiento que termina antes de hoy';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('paciente_id','__inexistente')));
        raise exception 'FALLO: receta a un paciente inexistente';
    exception when invalid_parameter_value then null; end;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('items', jsonb_build_array(
                jsonb_build_object('medicamento_id','__med_inexistente','cantidad','1',
                    'fecha_inicio',hoy::text,'fecha_fin',(hoy+1)::text,'horas',jsonb_build_array('08:00'))))));
        raise exception 'FALLO: medicamento inexistente';
    exception when invalid_parameter_value then null; end;

    -- Editar reemplaza los ítems por completo.
    datos := public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
        receta || jsonb_build_object('id', id_receta, 'items', jsonb_build_array(
            jsonb_build_object('medicamento_id','__med_tab','concentracion','250','cantidad','1',
                'fecha_inicio',hoy::text,'fecha_fin',(hoy+3)::text,'horas',jsonb_build_array('07:30'))))));
    recetas := datos->'recetas';
    if jsonb_array_length(recetas) <> 1 or jsonb_array_length(recetas->0->'items') <> 1
        or recetas->0->'items'->0->>'concentracion' <> '250.000' then
        raise exception 'FALLO: la edición no reemplazó los medicamentos';
    end if;

    -- Suspender bloquea la edición; reactivar la devuelve.
    datos := public.api_medica('cambiar_estado_receta', medico,
        jsonb_build_object('p_id', id_receta, 'p_estado','SUSPENDIDA'));
    if datos->'recetas'->0->>'estado' <> 'SUSPENDIDA' then
        raise exception 'FALLO: no se suspendió la receta';
    end if;
    begin
        perform public.api_medica('guardar_receta', medico, jsonb_build_object('p_receta',
            receta || jsonb_build_object('id', id_receta)));
        raise exception 'FALLO: se editó una receta suspendida';
    exception when unique_violation then null; end;
    begin
        perform public.api_medica('cambiar_estado_receta', paciente,
            jsonb_build_object('p_id', id_receta, 'p_estado','ACTIVA'));
        raise exception 'FALLO: el paciente cambió el estado';
    exception when insufficient_privilege then null; end;
    perform public.api_medica('cambiar_estado_receta', medico,
        jsonb_build_object('p_id', id_receta, 'p_estado','ACTIVA'));

    -- Un tratamiento que ya empezó no se borra: se suspende.
    begin
        perform public.api_medica('eliminar_receta', medico, jsonb_build_object('p_id', id_receta));
        raise exception 'FALLO: se borró un tratamiento ya iniciado';
    exception when unique_violation then null; end;

    -- Uno que todavía no empieza sí se puede borrar.
    datos := public.api_medica('guardar_receta', otro_medico, jsonb_build_object('p_receta',
        jsonb_build_object('paciente_id','__rec_b','fecha',hoy::text,'items', jsonb_build_array(
            jsonb_build_object('medicamento_id','__med_tab','concentracion','500','cantidad','1',
                'fecha_inicio',(hoy+2)::text,'fecha_fin',(hoy+5)::text,'horas',jsonb_build_array('10:00'))))));
    select r.valor->>'id' into id_futura from jsonb_array_elements(datos->'recetas') as r(valor)
        where r.valor->>'paciente_id' = '__rec_b';
    insert into __rec_ids values ('futura', id_futura);
    datos := public.api_medica('eliminar_receta', medico, jsonb_build_object('p_id', id_futura));
    if jsonb_array_length(datos->'recetas') <> 1 then
        raise exception 'FALLO: no se eliminó la receta futura';
    end if;
    begin
        perform public.api_medica('eliminar_receta', medico, jsonb_build_object('p_id','__no_existe'));
        raise exception 'FALLO: se eliminó una receta inexistente';
    exception when invalid_parameter_value then null; end;
end; $$;

-- Las comprobaciones de cascada necesitan leer las tablas, que la API no expone.
reset role;
do $$
declare id_receta text := (select valor from __rec_ids where clave = 'receta');
    id_futura text := (select valor from __rec_ids where clave = 'futura');
begin
    if (select count(*) from public.item_receta where receta_id = id_futura) <> 0 then
        raise exception 'FALLO: quedaron ítems de la receta eliminada';
    end if;
    -- Tras editar queda un solo ítem con un solo horario, y nada huérfano.
    if (select count(*) from public.horas) <> 1
        or (select count(*) from public.item_receta) <> 1 then
        raise exception 'FALLO: quedaron ítems u horarios huérfanos';
    end if;
    if (select count(*) from public.horas h
        join public.item_receta i on i.id = h.item_receta_id
        where i.receta_id = id_receta and h.hora = '07:30') <> 1 then
        raise exception 'FALLO: el horario editado no quedó guardado';
    end if;
end; $$;
rollback;
