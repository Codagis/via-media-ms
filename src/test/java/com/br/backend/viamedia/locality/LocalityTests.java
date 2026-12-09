package com.br.backend.viamedia.locality;

import com.br.backend.viamedia.support.SecurityTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes das listas de referência dos formulários: os 20 distritos e regiões autónomas com os 308 concelhos, na
 * ordem das listas, e os indicativos de telefone com Portugal primeiro. São públicas e guardam-se em cache.
 *
 * @author kauaferr0412
 * @version 1.0.0
 * @since 09/12/2026
 */
@SpringBootTest
@AutoConfigureMockMvc
class LocalityTests extends SecurityTestSupport {

	@Autowired
	MockMvc mvc;

	@Test
	void locationsArePublicWithEveryDistrictAndMunicipality() throws Exception {
		mvc.perform(get("/api/v1/locations"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("max-age=86400")))
				.andExpect(jsonPath("$", hasSize(20)))
				.andExpect(jsonPath("$[0].district").value("Aveiro"))
				.andExpect(jsonPath("$[0].municipalities[0]").value("Águeda"))
				.andExpect(jsonPath("$[?(@.district == 'Lisboa')].municipalities[*]", hasItems("Lisboa", "Sintra", "Cascais")))
				.andExpect(jsonPath("$[*].municipalities[*]", hasSize(308)));
	}

	@Test
	void phoneCodesArePublicWithPortugalFirst() throws Exception {
		mvc.perform(get("/api/v1/phone-codes"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("max-age=86400")))
				.andExpect(jsonPath("$", hasSize(12)))
				.andExpect(jsonPath("$[0].dialCode").value("351"))
				.andExpect(jsonPath("$[0].isoCode").value("PT"))
				.andExpect(jsonPath("$[0].country").value("Portugal"))
				.andExpect(jsonPath("$[1].isoCode").value("BR"));
	}

}
