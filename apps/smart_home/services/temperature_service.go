package services

import (
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// CurrentTemperature mirrors the new To-Be Monitoring Service response.
type CurrentTemperature struct {
	LocationID  string   `json:"locationId"`
	DeviceID    *string  `json:"deviceId,omitempty"`
	Value       float64  `json:"value"`
	Unit        string   `json:"unit"`
	Status      string   `json:"status"`
	Source      string   `json:"source"`
	MeasuredAt  string   `json:"measuredAt"` // ISO-8601 string (parsed on-demand)
	Description *string  `json:"description,omitempty"`
}

// TemperatureService handles fetching temperature data from Monitoring Service.
type TemperatureService struct {
	BaseURL    string
	HTTPClient *http.Client
}

// NewTemperatureService creates a new temperature client.
func NewTemperatureService(baseURL string) *TemperatureService {
	return &TemperatureService{
		BaseURL: strings.TrimRight(baseURL, "/"),
		HTTPClient: &http.Client{
			Timeout: 10 * time.Second,
		},
	}
}

// GetTemperature fetches temperature data for a specific location.
func (s *TemperatureService) GetTemperature(location string) (*CurrentTemperature, error) {
	endpointURL := fmt.Sprintf("%s/locations/%s/temperature/current", s.BaseURL, url.PathEscape(location))

	resp, err := s.HTTPClient.Get(endpointURL)
	if err != nil {
		return nil, fmt.Errorf("error fetching telemetry data: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("unexpected status code: %d", resp.StatusCode)
	}

	var temp CurrentTemperature
	if err := json.NewDecoder(resp.Body).Decode(&temp); err != nil {
		return nil, fmt.Errorf("error decoding telemetry response: %w", err)
	}

	return &temp, nil
}

// GetTemperatureByID is kept for backward compatibility but delegates to GetTemperature
// since the new telemetry service no longer exposes /sensors/{id}/temperature/current.
func (s *TemperatureService) GetTemperatureByID(sensorID string) (*CurrentTemperature, error) {
	// Use location as "sensor-{id}" which the monitoring service still handles
	// via the temperature-api fallback.
	return s.GetTemperature(fmt.Sprintf("sensor-%s", sensorID))
}
