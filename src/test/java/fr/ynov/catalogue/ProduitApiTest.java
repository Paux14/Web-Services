package fr.ynov.catalogue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ProduitApiTest {

    private static final String BASE = "/api/v1/produits";

    @Autowired
    MockMvc mvc;

    private static String corps(String reference, String prixVente, int stock) {
        return """
                {"nom":"Webcam HD","reference":"%s","prixVente":%s,"prixAchat":12.00,
                 "stock":%d,"categorie":"video","statut":"EN_VENTE"}""".formatted(reference, prixVente, stock);
    }

    @Test
    void listePagineeSansPrixAchat() throws Exception {
        mvc.perform(get(BASE).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.items[0].prixAchat").doesNotExist());
    }

    @Test
    void tailleDePageBornee() throws Exception {
        mvc.perform(get(BASE).param("size", "100000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void filtreParCategorieEtMotCle() throws Exception {
        mvc.perform(get(BASE).param("categorie", "ecrans").param("q", "INCURVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].reference").value("ECRAN-04"));
    }

    @Test
    void produitInexistantDonne404ProblemDetails() throws Exception {
        mvc.perform(get(BASE + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Produit introuvable"))
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    void creationDonne201EtLocationEtIgnoreIdImpose() throws Exception {
        String avecId = corps("WEBCAM-06", "39.90", 10).replace("{", "{\"id\":1,");
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(avecId))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(BASE + "/6")))
                .andExpect(jsonPath("$.id").value(6));

        mvc.perform(get(BASE + "/1")).andExpect(jsonPath("$.reference").value("CLAVIER-01"));
    }

    @Test
    void creationInvalideDonne400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(corps("WEBCAM-06", "-5", -3)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void referenceEnDoubleDonne409() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(corps("CLAVIER-01", "39.90", 10)))
                .andExpect(status().isConflict());
    }

    @Test
    void miseAJourAvecEtagObsoleteDonne412() throws Exception {
        MvcResult lecture = mvc.perform(get(BASE + "/1")).andExpect(status().isOk()).andReturn();
        String etag = lecture.getResponse().getHeader("ETag");

        mvc.perform(put(BASE + "/1").header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON).content(corps("CLAVIER-01", "45.00", 50)))
                .andExpect(status().isOk());

        mvc.perform(put(BASE + "/1").header("If-Match", etag)
                        .contentType(MediaType.APPLICATION_JSON).content(corps("CLAVIER-01", "40.00", 50)))
                .andExpect(status().isPreconditionFailed());
    }

    @Test
    void getConditionnelDonne304() throws Exception {
        String etag = mvc.perform(get(BASE + "/1")).andReturn().getResponse().getHeader("ETag");
        mvc.perform(get(BASE + "/1").header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void sortieDeStock() throws Exception {
        mvc.perform(post(BASE + "/4/sorties-stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(0))
                .andExpect(jsonPath("$.statut").value("EPUISE"));

        mvc.perform(post(BASE + "/4/sorties-stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":1}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.disponible").value(0));
    }

    @Test
    void sortieDeStockQuantiteNegativeRefusee() throws Exception {
        mvc.perform(post(BASE + "/1/sorties-stock").contentType(MediaType.APPLICATION_JSON).content("{\"quantite\":-10}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void suppressionDonne204PuisLeProduitEstIntrouvable() throws Exception {
        mvc.perform(delete(BASE + "/1")).andExpect(status().isNoContent());
        mvc.perform(delete(BASE + "/1")).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/1")).andExpect(status().isNotFound());
    }

    @Test
    void suppressionEnGetImpossible() throws Exception {
        mvc.perform(get("/api/deleteProduit").param("id", "1")).andExpect(status().isNotFound());
    }

    @Test
    void statistiquesSansConfigurationTechnique() throws Exception {
        mvc.perform(get(BASE + "/statistiques"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreProduits").value(5))
                .andExpect(content().string(not(containsString("jdbc"))));
    }
}
