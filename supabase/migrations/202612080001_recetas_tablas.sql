-- Ejecutar tras 202612070003. Crea el esquema de recetas con horarios de toma.
-- Alcance: frecuencia diaria en horas concretas. La notificación la programa el
-- teléfono del paciente; aquí solo se guarda qué, cuánto, desde cuándo y a qué hora.
begin;

-- Catálogo fijo de presentaciones. unidad_concentracion nula = el tipo no la lleva.
create table public.tipos_medicamento (
    id text primary key check (length(trim(id)) > 0),
    nombre text not null unique check (length(trim(nombre)) > 0),
    unidad_concentracion text,
    unidad_cantidad text not null check (length(trim(unidad_cantidad)) > 0)
);

create table public.medicamentos (
    id text primary key check (length(trim(id)) > 0),
    tipo_id text not null references public.tipos_medicamento(id) on delete restrict,
    nombre text not null check (length(trim(nombre)) > 0)
);
-- Convive Paracetamol tableta con Paracetamol líquido, pero no dos iguales.
create unique index medicamentos_nombre_tipo_unico
    on public.medicamentos (lower(nombre), tipo_id);
create index medicamentos_tipo on public.medicamentos(tipo_id);

-- estado: ACTIVA o SUSPENDIDA. El fin natural del tratamiento NO se guarda aquí,
-- se deduce de item_receta.fecha_fin, para no depender de un proceso periódico.
create table public.recetas (
    id text primary key check (length(trim(id)) > 0),
    paciente_id text not null references public.pacientes(id) on delete restrict,
    medico_uid text not null check (length(trim(medico_uid)) > 0),
    fecha date not null,
    notas text,
    estado text not null default 'ACTIVA' check (estado in ('ACTIVA', 'SUSPENDIDA')),
    creado_en timestamptz not null default now()
);
create index recetas_paciente on public.recetas(paciente_id, fecha);

create table public.item_receta (
    id text primary key check (length(trim(id)) > 0),
    receta_id text not null references public.recetas(id) on delete cascade,
    medicamento_id text not null references public.medicamentos(id) on delete restrict,
    concentracion numeric(10,3) check (concentracion > 0),
    cantidad numeric(10,3) not null check (cantidad > 0),
    frecuencia text not null default 'DIARIA' check (frecuencia in ('DIARIA')),
    fecha_inicio date not null,
    fecha_fin date not null,
    notas text,
    check (fecha_fin >= fecha_inicio)
);
create index item_receta_receta on public.item_receta(receta_id);

-- Hora local del paciente, mismo formato que citas.hora.
create table public.horas (
    id text primary key check (length(trim(id)) > 0),
    item_receta_id text not null references public.item_receta(id) on delete cascade,
    hora text not null check (hora ~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'),
    unique (item_receta_id, hora)
);

-- Nadie llega directo desde el teléfono: todo pasa por la Edge Function.
alter table public.tipos_medicamento enable row level security;
alter table public.medicamentos enable row level security;
alter table public.recetas enable row level security;
alter table public.item_receta enable row level security;
alter table public.horas enable row level security;
revoke all on public.tipos_medicamento, public.medicamentos, public.recetas,
    public.item_receta, public.horas from anon, authenticated;

insert into public.tipos_medicamento (id, nombre, unidad_concentracion, unidad_cantidad) values
    (gen_random_uuid()::text, 'Cápsula',     'mg',  'cápsula'),
    (gen_random_uuid()::text, 'Tableta',     'mg',  'tableta'),
    (gen_random_uuid()::text, 'Líquido',     'ml',  'ml'),
    (gen_random_uuid()::text, 'Tópico',      null,  'aplicación'),
    (gen_random_uuid()::text, 'Gotas',       null,  'gota'),
    (gen_random_uuid()::text, 'Polvo',       'mg',  'sobre'),
    (gen_random_uuid()::text, 'Inyección',   'ml',  'ml'),
    (gen_random_uuid()::text, 'Espuma',      null,  'aplicación'),
    (gen_random_uuid()::text, 'Parche',      'mcg', 'parche'),
    (gen_random_uuid()::text, 'Inhalador',   'mcg', 'inhalación'),
    (gen_random_uuid()::text, 'Spray',       null,  'aplicación'),
    (gen_random_uuid()::text, 'Supositorio', 'mg',  'supositorio');

commit;
