--
-- PostgreSQL database dump
--

\restrict oFHbTBchaGf9LuGpkOMWzTngHPWVbkbb9G86n4fIF5n3ZQRJOeDr4gaqL6Kr4Ex

-- Dumped from database version 16.15
-- Dumped by pg_dump version 16.15

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: eliminar_datos_de_prueba(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.eliminar_datos_de_prueba() RETURNS void
    LANGUAGE plpgsql SECURITY DEFINER
    SET search_path TO 'public', 'pg_temp'
    AS $$
DECLARE
    -- Cabeceras que pierden alguna línea. Se guardan para borrar solo las que queden
    -- vacías por esta limpieza.
    ventas_afectadas  integer[];
    compras_afectadas integer[];
BEGIN
    -- Los filtros están fijos y no se reciben como parámetros, para que la función no
    -- pueda usarse con otros criterios.

    -- Líneas de ventas de usuarios de prueba o de productos de prueba.
    WITH eliminadas AS (
        DELETE FROM detalle_ventas d
        USING ventas v, usuarios u, productos p
        WHERE v.id_venta = d.id_venta
          AND u.id_usuario = v.id_usuario
          AND p.id_producto = d.id_producto
          AND (u.correo LIKE 'test-%' OR p.codigo LIKE 'TEST-%')
        RETURNING d.id_venta
    )
    SELECT array_agg(DISTINCT id_venta) INTO ventas_afectadas FROM eliminadas;

    -- Una venta real que además tenga un producto real conserva su cabecera y esa línea.
    DELETE FROM ventas v
    WHERE v.id_venta = ANY (ventas_afectadas)
      AND NOT EXISTS (SELECT 1 FROM detalle_ventas d WHERE d.id_venta = v.id_venta);

    -- Cabeceras de usuarios de prueba insertadas sin detalle por una prueba de repositorio.
    DELETE FROM ventas v
    USING usuarios u
    WHERE u.id_usuario = v.id_usuario
      AND u.correo LIKE 'test-%';

    -- Lo mismo para las compras, con los proveedores de prueba.
    WITH eliminadas AS (
        DELETE FROM detalle_compras d
        USING compras c, proveedores pr, productos p
        WHERE c.id_compra = d.id_compra
          AND pr.id_proveedor = c.id_proveedor
          AND p.id_producto = d.id_producto
          AND (pr.nombre LIKE 'TEST-%' OR p.codigo LIKE 'TEST-%')
        RETURNING d.id_compra
    )
    SELECT array_agg(DISTINCT id_compra) INTO compras_afectadas FROM eliminadas;

    DELETE FROM compras c
    WHERE c.id_compra = ANY (compras_afectadas)
      AND NOT EXISTS (SELECT 1 FROM detalle_compras d WHERE d.id_compra = c.id_compra);

    DELETE FROM compras c
    USING proveedores pr
    WHERE pr.id_proveedor = c.id_proveedor
      AND pr.nombre LIKE 'TEST-%';

    DELETE FROM productos WHERE codigo LIKE 'TEST-%';
    DELETE FROM proveedores WHERE nombre LIKE 'TEST-%';

    -- Si un usuario de prueba anuló una venta real, la llave foránea detiene la limpieza
    -- con un error. Es intencional: borrar al responsable dañaría el registro de RF-10.
    PERFORM eliminar_usuarios_de_prueba();
END;
$$;


--
-- Name: FUNCTION eliminar_datos_de_prueba(); Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON FUNCTION public.eliminar_datos_de_prueba() IS 'Borra ventas, compras, productos, proveedores y usuarios de las pruebas (prefijos TEST- y test-). No ajusta el stock de productos reales. Solo la usan las pruebas; la aplicación no la llama.';


--
-- Name: eliminar_usuarios_de_prueba(); Type: FUNCTION; Schema: public; Owner: -
--

CREATE FUNCTION public.eliminar_usuarios_de_prueba() RETURNS integer
    LANGUAGE sql SECURITY DEFINER
    SET search_path TO 'public', 'pg_temp'
    AS $$
    WITH eliminados AS (
        -- El filtro está fijo en la función y no se recibe como parámetro, para que no
        -- pueda usarse para borrar usuarios reales.
        DELETE FROM usuarios
        WHERE correo LIKE 'test-%'
        RETURNING 1
    )
    SELECT count(*)::integer FROM eliminados;
$$;


--
-- Name: FUNCTION eliminar_usuarios_de_prueba(); Type: COMMENT; Schema: public; Owner: -
--

COMMENT ON FUNCTION public.eliminar_usuarios_de_prueba() IS 'Borra los usuarios creados por las pruebas automáticas (correo LIKE ''test-%''). Solo la usan las pruebas; el código de la aplicación no la llama.';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: categorias; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.categorias (
    id_categoria integer NOT NULL,
    nombre character varying(100) NOT NULL
);


--
-- Name: categorias_id_categoria_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.categorias_id_categoria_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: categorias_id_categoria_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.categorias_id_categoria_seq OWNED BY public.categorias.id_categoria;


--
-- Name: compras; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.compras (
    id_compra integer NOT NULL,
    fecha date DEFAULT CURRENT_DATE NOT NULL,
    id_proveedor integer NOT NULL
);


--
-- Name: compras_id_compra_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.compras_id_compra_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: compras_id_compra_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.compras_id_compra_seq OWNED BY public.compras.id_compra;


--
-- Name: detalle_compras; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.detalle_compras (
    id_detalle integer NOT NULL,
    id_compra integer NOT NULL,
    id_producto integer NOT NULL,
    cantidad integer NOT NULL,
    precio numeric(12,2) NOT NULL,
    CONSTRAINT detalle_compras_cantidad_check CHECK ((cantidad > 0)),
    CONSTRAINT detalle_compras_precio_check CHECK ((precio >= (0)::numeric))
);


--
-- Name: detalle_compras_id_detalle_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.detalle_compras_id_detalle_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: detalle_compras_id_detalle_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.detalle_compras_id_detalle_seq OWNED BY public.detalle_compras.id_detalle;


--
-- Name: detalle_ventas; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.detalle_ventas (
    id_detalle integer NOT NULL,
    id_venta integer NOT NULL,
    id_producto integer NOT NULL,
    cantidad integer NOT NULL,
    precio numeric(12,2) NOT NULL,
    CONSTRAINT detalle_ventas_cantidad_check CHECK ((cantidad > 0)),
    CONSTRAINT detalle_ventas_precio_check CHECK ((precio >= (0)::numeric))
);


--
-- Name: detalle_ventas_id_detalle_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.detalle_ventas_id_detalle_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: detalle_ventas_id_detalle_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.detalle_ventas_id_detalle_seq OWNED BY public.detalle_ventas.id_detalle;


--
-- Name: productos; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.productos (
    id_producto integer NOT NULL,
    nombre character varying(150) NOT NULL,
    precio numeric(12,2) NOT NULL,
    stock integer DEFAULT 0 NOT NULL,
    fecha_vencimiento date,
    id_categoria integer NOT NULL,
    codigo character varying(50) NOT NULL,
    CONSTRAINT chk_productos_nombre CHECK ((btrim((nombre)::text) <> ''::text)),
    CONSTRAINT chk_productos_precio CHECK ((precio > (0)::numeric)),
    CONSTRAINT productos_stock_check CHECK ((stock >= 0))
);


--
-- Name: productos_id_producto_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.productos_id_producto_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: productos_id_producto_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.productos_id_producto_seq OWNED BY public.productos.id_producto;


--
-- Name: proveedores; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.proveedores (
    id_proveedor integer NOT NULL,
    nombre character varying(100) NOT NULL,
    contacto character varying(100),
    telefono character varying(20),
    correo character varying(254),
    CONSTRAINT chk_proveedores_nombre CHECK ((btrim((nombre)::text) <> ''::text))
);


--
-- Name: proveedores_id_proveedor_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.proveedores_id_proveedor_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: proveedores_id_proveedor_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.proveedores_id_proveedor_seq OWNED BY public.proveedores.id_proveedor;


--
-- Name: usuarios; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.usuarios (
    id_usuario integer NOT NULL,
    nombre character varying(100) NOT NULL,
    correo character varying(150) NOT NULL,
    contrasena character varying(255) NOT NULL,
    rol character varying(50) NOT NULL,
    CONSTRAINT chk_usuarios_correo_minusculas CHECK (((correo)::text = lower((correo)::text))),
    CONSTRAINT chk_usuarios_nombre CHECK ((btrim((nombre)::text) <> ''::text)),
    CONSTRAINT chk_usuarios_rol CHECK (((rol)::text = ANY ((ARRAY['ADMINISTRADOR'::character varying, 'GERENTE'::character varying, 'AUXILIAR_INVENTARIOS'::character varying, 'CAJERO'::character varying, 'COMPRAS'::character varying])::text[])))
);


--
-- Name: usuarios_id_usuario_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.usuarios_id_usuario_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: usuarios_id_usuario_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.usuarios_id_usuario_seq OWNED BY public.usuarios.id_usuario;


--
-- Name: ventas; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ventas (
    id_venta integer NOT NULL,
    fecha date DEFAULT CURRENT_DATE NOT NULL,
    id_usuario integer NOT NULL,
    estado character varying(20) DEFAULT 'REGISTRADA'::character varying NOT NULL,
    fecha_anulacion timestamp with time zone,
    motivo_anulacion character varying(255),
    id_usuario_anulacion integer,
    CONSTRAINT chk_ventas_anulacion CHECK (((((estado)::text = 'ANULADA'::text) AND (fecha_anulacion IS NOT NULL) AND (motivo_anulacion IS NOT NULL) AND (id_usuario_anulacion IS NOT NULL)) OR (((estado)::text = 'REGISTRADA'::text) AND (fecha_anulacion IS NULL) AND (motivo_anulacion IS NULL) AND (id_usuario_anulacion IS NULL)))),
    CONSTRAINT chk_ventas_estado CHECK (((estado)::text = ANY ((ARRAY['REGISTRADA'::character varying, 'ANULADA'::character varying])::text[])))
);


--
-- Name: ventas_id_venta_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ventas_id_venta_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ventas_id_venta_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ventas_id_venta_seq OWNED BY public.ventas.id_venta;


--
-- Name: categorias id_categoria; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorias ALTER COLUMN id_categoria SET DEFAULT nextval('public.categorias_id_categoria_seq'::regclass);


--
-- Name: compras id_compra; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.compras ALTER COLUMN id_compra SET DEFAULT nextval('public.compras_id_compra_seq'::regclass);


--
-- Name: detalle_compras id_detalle; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_compras ALTER COLUMN id_detalle SET DEFAULT nextval('public.detalle_compras_id_detalle_seq'::regclass);


--
-- Name: detalle_ventas id_detalle; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_ventas ALTER COLUMN id_detalle SET DEFAULT nextval('public.detalle_ventas_id_detalle_seq'::regclass);


--
-- Name: productos id_producto; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.productos ALTER COLUMN id_producto SET DEFAULT nextval('public.productos_id_producto_seq'::regclass);


--
-- Name: proveedores id_proveedor; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.proveedores ALTER COLUMN id_proveedor SET DEFAULT nextval('public.proveedores_id_proveedor_seq'::regclass);


--
-- Name: usuarios id_usuario; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuarios ALTER COLUMN id_usuario SET DEFAULT nextval('public.usuarios_id_usuario_seq'::regclass);


--
-- Name: ventas id_venta; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ventas ALTER COLUMN id_venta SET DEFAULT nextval('public.ventas_id_venta_seq'::regclass);


--
-- Name: categorias categorias_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT categorias_pkey PRIMARY KEY (id_categoria);


--
-- Name: compras compras_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.compras
    ADD CONSTRAINT compras_pkey PRIMARY KEY (id_compra);


--
-- Name: detalle_compras detalle_compras_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_compras
    ADD CONSTRAINT detalle_compras_pkey PRIMARY KEY (id_detalle);


--
-- Name: detalle_ventas detalle_ventas_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_ventas
    ADD CONSTRAINT detalle_ventas_pkey PRIMARY KEY (id_detalle);


--
-- Name: productos productos_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.productos
    ADD CONSTRAINT productos_pkey PRIMARY KEY (id_producto);


--
-- Name: proveedores proveedores_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.proveedores
    ADD CONSTRAINT proveedores_pkey PRIMARY KEY (id_proveedor);


--
-- Name: categorias uq_categorias_nombre; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.categorias
    ADD CONSTRAINT uq_categorias_nombre UNIQUE (nombre);


--
-- Name: productos uq_productos_codigo; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.productos
    ADD CONSTRAINT uq_productos_codigo UNIQUE (codigo);


--
-- Name: usuarios usuarios_correo_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_correo_key UNIQUE (correo);


--
-- Name: usuarios usuarios_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.usuarios
    ADD CONSTRAINT usuarios_pkey PRIMARY KEY (id_usuario);


--
-- Name: ventas ventas_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ventas
    ADD CONSTRAINT ventas_pkey PRIMARY KEY (id_venta);


--
-- Name: idx_compras_fecha; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_compras_fecha ON public.compras USING btree (fecha);


--
-- Name: idx_compras_id_proveedor; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_compras_id_proveedor ON public.compras USING btree (id_proveedor);


--
-- Name: idx_detalle_compras_id_producto; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_detalle_compras_id_producto ON public.detalle_compras USING btree (id_producto);


--
-- Name: idx_detalle_ventas_id_producto; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_detalle_ventas_id_producto ON public.detalle_ventas USING btree (id_producto);


--
-- Name: idx_productos_id_categoria; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_productos_id_categoria ON public.productos USING btree (id_categoria);


--
-- Name: idx_ventas_fecha; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ventas_fecha ON public.ventas USING btree (fecha);


--
-- Name: uq_proveedores_nombre; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_proveedores_nombre ON public.proveedores USING btree (lower((nombre)::text));


--
-- Name: compras fk_compra_proveedor; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.compras
    ADD CONSTRAINT fk_compra_proveedor FOREIGN KEY (id_proveedor) REFERENCES public.proveedores(id_proveedor);


--
-- Name: detalle_compras fk_detalle_compra; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_compras
    ADD CONSTRAINT fk_detalle_compra FOREIGN KEY (id_compra) REFERENCES public.compras(id_compra);


--
-- Name: detalle_compras fk_detalle_compra_producto; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_compras
    ADD CONSTRAINT fk_detalle_compra_producto FOREIGN KEY (id_producto) REFERENCES public.productos(id_producto);


--
-- Name: detalle_ventas fk_detalle_venta; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_ventas
    ADD CONSTRAINT fk_detalle_venta FOREIGN KEY (id_venta) REFERENCES public.ventas(id_venta);


--
-- Name: detalle_ventas fk_detalle_venta_producto; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.detalle_ventas
    ADD CONSTRAINT fk_detalle_venta_producto FOREIGN KEY (id_producto) REFERENCES public.productos(id_producto);


--
-- Name: productos fk_producto_categoria; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.productos
    ADD CONSTRAINT fk_producto_categoria FOREIGN KEY (id_categoria) REFERENCES public.categorias(id_categoria);


--
-- Name: ventas fk_venta_usuario; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ventas
    ADD CONSTRAINT fk_venta_usuario FOREIGN KEY (id_usuario) REFERENCES public.usuarios(id_usuario);


--
-- Name: ventas fk_venta_usuario_anulacion; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ventas
    ADD CONSTRAINT fk_venta_usuario_anulacion FOREIGN KEY (id_usuario_anulacion) REFERENCES public.usuarios(id_usuario);


--
-- PostgreSQL database dump complete
--

\unrestrict oFHbTBchaGf9LuGpkOMWzTngHPWVbkbb9G86n4fIF5n3ZQRJOeDr4gaqL6Kr4Ex

