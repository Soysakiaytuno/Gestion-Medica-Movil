-- Aplicar después de 202612070002, junto con la app que usa Room v3.
-- Cambia solo el contrato de lectura; no modifica ni elimina datos.
begin;
create or replace function public.datos_medicos() returns jsonb
language plpgsql security definer set search_path = '' as $$
declare perfil public.perfil_verificado := public.mi_perfil();
begin
    if perfil.uid is null then raise insufficient_privilege using message = 'Perfil no autorizado'; end if;
    return jsonb_build_object(
        'pacientes', (select coalesce(jsonb_agg(to_jsonb(p) order by p.nombre, p.id), '[]')
            from public.pacientes p where perfil.rol = 'MEDICO' or p.id = perfil.paciente_id),
        'citas', (select coalesce(jsonb_agg(to_jsonb(c) order by c.fecha, c.hora, c.id), '[]')
            from public.citas c where perfil.rol = 'MEDICO' or c.paciente_id = perfil.paciente_id),
        'diagnosticos', (select coalesce(jsonb_agg(to_jsonb(d) order by d.fecha desc, d.creado_en desc, d.id), '[]')
            from public.diagnosticos d where perfil.rol = 'MEDICO' or d.paciente_id = perfil.paciente_id)
    );
end;
$$;
commit;
