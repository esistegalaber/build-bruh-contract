// Red stub for the generated client (client.gen.go): delete this file when the generated client is committed.
package api

import (
	"context"
	"errors"
	"net/http"
)

type IBuild struct {
	Branch      string `json:"branch"`
	BuildNumber int64  `json:"buildNumber"`
	Id          *int64 `json:"id,omitempty"`
	Project     string `json:"project"`
}

type BuildId = int64

type GetBuildResponse struct {
	Body         []byte
	HTTPResponse *http.Response
	JSON200      *IBuild
}

type ClientWithResponses struct{}

func NewClientWithResponses(server string) (*ClientWithResponses, error) {
	return nil, errors.New("not implemented")
}

func (c *ClientWithResponses) GetBuildWithResponse(ctx context.Context, buildId BuildId) (*GetBuildResponse, error) {
	return nil, errors.New("not implemented")
}
