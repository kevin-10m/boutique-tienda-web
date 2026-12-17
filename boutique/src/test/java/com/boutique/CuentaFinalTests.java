package com.boutique;

import com.boutique.domain.*;
import com.boutique.repository.*;
import com.boutique.service.*;
import java.time.Instant;
import java.util.regex.Pattern;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.mail.host=correo.test",
        "spring.datasource.url=jdbc:h2:mem:cuentas;MODE=MySQL;DB_CLOSE_DELAY=-1"})
class CuentaFinalTests {
    @Autowired WebApplicationContext contexto;
    @Autowired ClientaService cuentas;
    @Autowired ClientaRepository clientas;
    @Autowired CategoriaRepository categorias;
    @Autowired ProductoRepository productos;
    @Autowired VarianteRepository variantes;
    @Autowired DeseoService deseos;
    @Autowired RecuperacionService recuperacion;
    @Autowired PasswordEncoder encoder;
    @MockitoBean JavaMailSender correo;
    MockMvc mvc;
    MockHttpSession sesion;
    String usuario;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", jakarta.servlet.Filter.class)).build();
        sesion = new MockHttpSession();
        usuario = java.util.UUID.randomUUID() + "@boutique.test";
        cuentas.registrar(usuario, "Original123");
    }

    String csrf(String ruta) throws Exception {
        var html = mvc.perform(get(ruta).session(sesion)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var campo = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(html);
        assertThat(campo.find()).isTrue();
        return campo.group(1);
    }

    void ingresar() throws Exception {
        mvc.perform(post("/cuenta/ingresar").session(sesion).param("_csrf", csrf("/cuenta"))
                .param("correo", usuario).param("clave", "Original123"))
                .andExpect(redirectedUrl("/catalogo"));
    }

    String enlace() {
        var mensaje = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(correo).send(mensaje.capture());
        assertThat(mensaje.getValue().getTo()).containsExactly(usuario);
        return mensaje.getValue().getText().split("codigo=")[1].split("\n")[0];
    }

    @Test
    void restablecerUnaSolaVez() throws Exception {
        mvc.perform(post("/auth/recuperar").session(sesion).param("_csrf", csrf("/auth/recuperar"))
                .param("correo", usuario)).andExpect(redirectedUrl("/auth/recuperar?solicitado"));
        String codigo = enlace();
        assertThat(cuentas.buscar(usuario).getRecuperacionHash()).isNotEqualTo(codigo);
        mvc.perform(post("/auth/restablecer").session(sesion)
                .param("_csrf", csrf("/auth/restablecer?codigo=" + codigo))
                .param("codigo", codigo).param("clave", "Nueva1234").param("confirmar", "Nueva1234"))
                .andExpect(redirectedUrl("/cuenta?restablecida"));
        assertThat(encoder.matches("Nueva1234", cuentas.buscar(usuario).getClaveHash())).isTrue();
        assertThat(recuperacion.cambiar(codigo, "OtraClave123")).isFalse();
    }

    @Test
    void enlaceVencido() {
        recuperacion.solicitar(usuario);
        var c = cuentas.buscar(usuario);
        c.setRecuperacionHasta(Instant.now().minusSeconds(1));
        clientas.save(c);
        assertThat(recuperacion.cambiar(enlace(), "Nueva1234")).isFalse();
    }

    @Test
    void perfilYListaRequierenSesion() throws Exception {
        for (String ruta : new String[]{"/cuenta/perfil", "/cuenta/deseos"}) {
            mvc.perform(get(ruta)).andExpect(status().is3xxRedirection());
        }
    }

    @Test
    void guardarPrendaYComprarConDireccionDelPerfil() throws Exception {
        ingresar();
        var categoria = new Categoria();
        categoria.setNombre("Vestidos");
        categorias.save(categoria);
        var p = new Producto();
        p.setCategoria(categoria);
        p.setNombre("Vestido azul");
        p.setDescripcion("Vestido de prueba");
        p.setPrecio(20000d);
        p.setExistencias(2);
        p.setImagen("/azul.jpg");
        productos.save(p);
        var v = new Variante();
        v.setProducto(p);
        v.setColor("Azul");
        v.setTalla("M");
        v.setExistencias(2);
        variantes.save(v);
        Integer id = p.getIdProducto();
        mvc.perform(post("/cuenta/deseos/" + id).session(sesion)
                .param("_csrf", csrf("/catalogo/producto/" + id))).andExpect(status().is3xxRedirection());
        deseos.guardar(usuario, id);
        deseos.quitar("otra@boutique.test", id);
        assertThat(deseos.listar(usuario)).hasSize(1);
        mvc.perform(post("/carrito/agregar").session(sesion).param("_csrf", csrf("/cuenta/deseos"))
                .param("varianteId", v.getId().toString()).param("cantidad", "1"))
                .andExpect(redirectedUrl("/carrito"));
        mvc.perform(post("/cuenta/perfil").session(sesion).param("_csrf", csrf("/cuenta/perfil"))
                .param("nombre", "Ana").param("telefono", "88881234").param("provincia", "Alajuela")
                .param("canton", "Palmares").param("distrito", "Palmares").param("direccion", "Casa verde")
                .param("rol", "ADMIN")).andExpect(redirectedUrl("/cuenta?actualizada"));
        assertThat(cuentas.buscar(usuario).getRol()).isEqualTo("CLIENTA");
        var html = mvc.perform(get("/checkout").session(sesion)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("Casa verde");
        mvc.perform(post("/cuenta/deseos/" + id + "/quitar").session(sesion)
                .param("_csrf", csrf("/cuenta"))).andExpect(status().is3xxRedirection());
        assertThat(deseos.listar(usuario)).isEmpty();
    }
}
