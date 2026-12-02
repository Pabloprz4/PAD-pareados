create table public.usuario_remezcla (
    usuario_id   uuid not null references auth.users (id) on delete cascade,
    id           uuid not null,
    obra_id      text not null references public.obra (id) on delete cascade,
    instruccion  text not null check (char_length(btrim(instruccion)) between 1 and 300),
    creada_en    timestamptz not null default now(),
    tipo_imagen  text not null check (tipo_imagen in ('image/jpeg', 'image/png', 'image/webp')),
    ruta_imagen  text generated always as (usuario_id::text || '/' || id::text) stored,
    primary key (usuario_id, id)
);

create index usuario_remezcla_obra_fecha_idx
    on public.usuario_remezcla (usuario_id, obra_id, creada_en desc);
create index usuario_remezcla_obra_fk_idx on public.usuario_remezcla (obra_id);

alter table public.usuario_remezcla enable row level security;

revoke all on table public.usuario_remezcla from anon, authenticated;
grant select, insert on table public.usuario_remezcla to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'ars-remezclas', 'ars-remezclas', false, 2097152,
    array['image/jpeg', 'image/png', 'image/webp']
);

create policy "registrar remezclas propias"
    on public.usuario_remezcla for insert to authenticated
    with check (
        usuario_id = (select auth.uid())
        and not coalesce((select (auth.jwt() ->> 'is_anonymous')::boolean), false)
    );

create policy "leer archivos de remezcla propios"
    on storage.objects for select to authenticated
    using (
        bucket_id = 'ars-remezclas'
        and storage.foldername(name) = array[(select auth.uid())::text]
        and not coalesce((select (auth.jwt() ->> 'is_anonymous')::boolean), false)
    );

create policy "subir archivos de remezcla propios"
    on storage.objects for insert to authenticated
    with check (
        bucket_id = 'ars-remezclas'
        and storage.foldername(name) = array[(select auth.uid())::text]
        and not coalesce((select (auth.jwt() ->> 'is_anonymous')::boolean), false)
    );

-- La ficha solo muestra la remezcla cuando el archivo ya está guardado.
create policy "leer remezclas propias guardadas"
    on public.usuario_remezcla for select to authenticated
    using (
        usuario_id = (select auth.uid())
        and not coalesce((select (auth.jwt() ->> 'is_anonymous')::boolean), false)
        and exists (
            select 1
            from storage.objects as archivo
            where archivo.bucket_id = 'ars-remezclas'
                and archivo.name = usuario_remezcla.ruta_imagen
        )
    );
