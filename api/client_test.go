package api_test

import (
	"context"
	"net/http"
	"net/http/httptest"
	"testing"

	"github.com/esistegalaber/build-bruh-contract/api"
)

// TC5: the generated client fetches a build from an API and returns it typed.
func TestClientWithResponsesFetchesABuild(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodGet || r.URL.Path != "/api/v1/builds/42" {
			http.Error(w, "unexpected "+r.Method+" "+r.URL.Path, http.StatusNotFound)
			return
		}
		w.Header().Set("Content-Type", "application/json")
		_, _ = w.Write([]byte(`{"id":42,"project":"backend","branch":"main","buildNumber":17,"data":{}}`))
	}))
	defer srv.Close()

	client, err := api.NewClientWithResponses(srv.URL)
	if err != nil {
		t.Fatalf("NewClientWithResponses: %v", err)
	}

	resp, err := client.GetBuildWithResponse(context.Background(), 42)
	if err != nil {
		t.Fatalf("GetBuildWithResponse: %v", err)
	}

	if resp.JSON200 == nil {
		t.Fatalf("JSON200 is nil, status %v, body %s", resp.HTTPResponse, resp.Body)
	}
	build := resp.JSON200
	if build.Id == nil || *build.Id != 42 || build.Project != "backend" || build.Branch != "main" || build.BuildNumber != 17 {
		t.Errorf("JSON200 = %+v, want build 42 of backend/main number 17", build)
	}
}
