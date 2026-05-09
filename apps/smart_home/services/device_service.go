package services

import (
	"encoding/json"
	"fmt"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// DeviceType mirrors device-service's embedded type object.
type DeviceType struct {
	ID          string `json:"id"`
	Code        string `json:"code"`
	Name        string `json:"name"`
	Category    string `json:"category"`
	DefaultUnit string `json:"defaultUnit,omitempty"`
	CreatedAt   string `json:"createdAt"`
}

// Device mirrors the new To-Be device-service response.
type Device struct {
	ID              string     `json:"id"`
	Type            DeviceType `json:"type"`
	LocationID      string     `json:"locationId"`
	LegacySensorID  *int       `json:"legacySensorId,omitempty"`
	SerialNumber    *string    `json:"serialNumber,omitempty"`
	Name            string     `json:"name"`
	Placement       string     `json:"placement"`
	Status          string     `json:"status"`
	FirmwareVersion *string    `json:"firmwareVersion,omitempty"`
	LastSeenAt      string     `json:"lastSeenAt"`
	CreatedAt       string     `json:"createdAt"`
	UpdatedAt       string     `json:"updatedAt"`
}

type DeviceService struct {
	BaseURL    string
	HTTPClient *http.Client
}

func NewDeviceService(baseURL string) *DeviceService {
	return &DeviceService{
		BaseURL: strings.TrimRight(baseURL, "/"),
		HTTPClient: &http.Client{
			Timeout: 10 * time.Second,
		},
	}
}

func (s *DeviceService) GetDevices() ([]Device, error) {
	endpointURL := fmt.Sprintf("%s/devices", s.BaseURL)
	resp, err := s.HTTPClient.Get(endpointURL)
	if err != nil {
		return nil, fmt.Errorf("error fetching devices: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("unexpected status code: %d", resp.StatusCode)
	}

	var devices []Device
	if err := json.NewDecoder(resp.Body).Decode(&devices); err != nil {
		return nil, fmt.Errorf("error decoding devices response: %w", err)
	}

	return devices, nil
}

func (s *DeviceService) GetDeviceByID(id string) (*Device, error) {
	endpointURL := fmt.Sprintf("%s/devices/%s", s.BaseURL, url.PathEscape(id))
	resp, err := s.HTTPClient.Get(endpointURL)
	if err != nil {
		return nil, fmt.Errorf("error fetching device by id: %w", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode == http.StatusNotFound {
		return nil, nil
	}

	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("unexpected status code: %d", resp.StatusCode)
	}

	var device Device
	if err := json.NewDecoder(resp.Body).Decode(&device); err != nil {
		return nil, fmt.Errorf("error decoding device response: %w", err)
	}

	return &device, nil
}
