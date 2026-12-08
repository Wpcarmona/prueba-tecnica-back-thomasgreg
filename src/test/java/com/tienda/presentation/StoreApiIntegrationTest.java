package com.tienda.presentation;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Prueba la API completa (seguridad, controladores, servicios y base de datos H2)
 * usando los datos de ejemplo que crea DataSeeder.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StoreApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("token").asText();
    }

    private String adminToken() throws Exception {
        return login("admin@tienda.com", "Admin123*");
    }

    private String customerToken() throws Exception {
        return login("cliente@tienda.com", "Cliente123*");
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    @DisplayName("El login devuelve token y el usuario sin contraseña")
    void loginReturnsTokenAndUser() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@tienda.com\",\"password\":\"Admin123*\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role", is("ADMIN")))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("Login con contraseña incorrecta responde 401 con mensaje")
    void wrongPassword() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@tienda.com\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Correo o contraseña incorrectos")));
    }

    @Test
    @DisplayName("Un correo inválido en el login responde 400")
    void invalidLoginBody() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-es-correo\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("El correo no es válido")));
    }

    @Test
    @DisplayName("Sin token las rutas protegidas responden 401")
    void withoutToken() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un token falso responde 401")
    void fakeToken() throws Exception {
        mvc.perform(get("/api/products").header("Authorization", bearer("falso")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Un cliente no puede crear productos ni entrar a rutas de administrador")
    void customerIsForbidden() throws Exception {
        String token = customerToken();

        mvc.perform(post("/api/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"category\":\"Y\",\"price\":10,\"active\":true}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/users").header("Authorization", bearer(token))).andExpect(status().isForbidden());
        mvc.perform(get("/api/reports/top-selling-products").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Un cliente puede consultar productos")
    void customerCanListProducts() throws Exception {
        mvc.perform(get("/api/products").header("Authorization", bearer(customerToken())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(8)));
    }

    @Test
    @DisplayName("Los filtros de búsqueda de productos funcionan")
    void productSearch() throws Exception {
        String token = customerToken();

        mvc.perform(get("/api/products").param("name", "mouse").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Mouse inalámbrico")));

        mvc.perform(get("/api/products").param("category", "audio").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$[0].name", is("Audífonos Bluetooth")));

        mvc.perform(get("/api/products").param("minPrice", "2000000").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("El administrador crea, edita y elimina un producto")
    void productCrud() throws Exception {
        String token = adminToken();

        String created = mvc.perform(post("/api/products").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Producto CRUD\",\"description\":\"d\",\"category\":\"Prueba\",\"price\":1500.50,\"active\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price", is(1500.50)))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(put("/api/products/" + id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Producto editado\",\"category\":\"Prueba\",\"price\":2000,\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Producto editado")))
                .andExpect(jsonPath("$.active", is(false)));

        mvc.perform(delete("/api/products/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/products/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Crear un producto con precio inválido responde 400")
    void invalidProduct() throws Exception {
        mvc.perform(post("/api/products").header("Authorization", bearer(adminToken()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"category\":\"Y\",\"price\":0,\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("El precio debe ser mayor a 0")));
    }

    @Test
    @DisplayName("Un cliente se registra, inicia sesión y no puede repetir el correo")
    void registerFlow() throws Exception {
        String email = "nuevo-" + UUID.randomUUID() + "@test.com";
        String body = "{\"name\":\"Nuevo\",\"email\":\"" + email + "\",\"password\":\"secreto1\"}";

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"secreto1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role", is("CUSTOMER")));
    }

    @Test
    @DisplayName("El administrador gestiona usuarios y no puede eliminarse a sí mismo")
    void userManagement() throws Exception {
        String token = adminToken();
        String email = "gestion-" + UUID.randomUUID() + "@test.com";

        String created = mvc.perform(post("/api/users").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Gestionado\",\"email\":\"" + email + "\",\"password\":\"secreto1\",\"role\":\"CUSTOMER\",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(delete("/api/users/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());

        long adminId = mapper.readTree(mvc.perform(get("/api/users").header("Authorization", bearer(token)))
                .andReturn().getResponse().getContentAsString()).findValuesAsText("email").indexOf("admin@tienda.com") + 1;
        mvc.perform(delete("/api/users/" + adminId).header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Flujo completo: un cliente hace un pedido y el stock, reportes y auditoría reflejan el cambio")
    void orderFlow() throws Exception {
        String admin = adminToken();

        // El admin crea un producto y le carga existencias
        String product = mvc.perform(post("/api/products").header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Flujo " + UUID.randomUUID() + "\",\"category\":\"Flujo\",\"price\":1000,\"active\":true}"))
                .andReturn().getResponse().getContentAsString();
        long productId = mapper.readTree(product).get("id").asLong();

        mvc.perform(put("/api/inventory/" + productId).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity", is(5)));

        // El cliente pide 2 unidades: el rango de ejemplo cubre hoy, así que recibe 10%
        String customer = customerToken();
        mvc.perform(post("/api/orders").header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":2}]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(2000.0)))
                .andExpect(jsonPath("$.discounts[0].percent", is(10)))
                .andExpect(jsonPath("$.total", is(1800.0)))
                .andExpect(jsonPath("$.customerName", is("Cliente Demo")));

        // Quedan 3 en el inventario
        JsonNode inventory = mapper.readTree(mvc.perform(get("/api/inventory").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsString());
        for (JsonNode item : inventory) {
            if (item.get("productId").asLong() == productId) {
                org.assertj.core.api.Assertions.assertThat(item.get("quantity").asInt()).isEqualTo(3);
            }
        }

        // No se puede pedir más de lo que hay
        mvc.perform(post("/api/orders").header("Authorization", bearer(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":4}]}"))
                .andExpect(status().isBadRequest());

        // El cliente ve su pedido, el admin también, y los reportes funcionan
        mvc.perform(get("/api/orders").header("Authorization", bearer(customer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/orders").header("Authorization", bearer(admin))).andExpect(status().isOk());
        mvc.perform(get("/api/reports/top-selling-products").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/reports/frequent-customers").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerName").isNotEmpty());
        mvc.perform(get("/api/reports/active-products").header("Authorization", bearer(admin)))
                .andExpect(status().isOk());

        // La auditoría registró lo ocurrido
        mvc.perform(get("/api/audit").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(3)));

        // El producto ya tiene pedidos: no se puede borrar
        mvc.perform(delete("/api/products/" + productId).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("El pedido aleatorio se crea y queda marcado como aleatorio")
    void randomOrder() throws Exception {
        mvc.perform(post("/api/orders/random").header("Authorization", bearer(customerToken())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.random", is(true)))
                .andExpect(jsonPath("$.items", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("El administrador lee y cambia el rango de descuento")
    void discountWindow() throws Exception {
        String token = adminToken();

        mvc.perform(get("/api/settings/discount-window").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startsAt").isNotEmpty());

        mvc.perform(put("/api/settings/discount-window").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startsAt\":\"2020-01-01T00:00\",\"endsAt\":\"2019-01-01T00:00\"}"))
                .andExpect(status().isBadRequest());

        // Se deja el rango como estaba (cubriendo hoy) para no afectar otras pruebas
        mvc.perform(put("/api/settings/discount-window").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startsAt\":\"2020-01-01T00:00\",\"endsAt\":\"2099-12-31T23:59\"}"))
                .andExpect(status().isOk());
    }
}
