package com.egalaber.buildbruh.client

import com.egalaber.buildbruh.client.invoker.ApiClient
import com.egalaber.buildbruh.client.model.IDeployment
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.web.client.RestClient
import spock.lang.Specification

import java.time.Instant

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess

class DeploymentClientSpec extends Specification {

    // TC3
    def "deployedAt of a deployment is read as a java.time.Instant"() {
        given: "the client against a mock API"
        def restClientBuilder = RestClient.builder()
        def server = MockRestServiceServer.bindTo(restClientBuilder).build()
        def api = new DeploymentsApi(new ApiClient(restClientBuilder.build()).setBasePath('http://api.test'))

        and: "GET /api/v1/deployments/{serverName} answers with an ISO timestamp"
        server.expect(requestTo('http://api.test/api/v1/deployments/staging-01'))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess('{"id":5,"serverName":"staging-01","deployedAt":"2026-12-11T10:15:30Z","builds":[],"data":{}}',
                        MediaType.APPLICATION_JSON))

        when:
        IDeployment deployment = api.currentDeployment('staging-01')

        then: "the model holds the timestamp as an Instant"
        server.verify()
        deployment.getDeployedAt() instanceof Instant
        deployment.getDeployedAt() == Instant.parse('2026-12-11T10:15:30Z')
    }
}
