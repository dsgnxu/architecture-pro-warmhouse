package main

import (
	"encoding/json"
	"log"
	"math"
	"math/rand"
	"net/http"
	"strings"
	"time"
)

type temperatureResponse struct {
	Value       float64   `json:"value"`
	Unit        string    `json:"unit"`
	Timestamp   time.Time `json:"timestamp"`
	Location    string    `json:"location"`
	Status      string    `json:"status"`
	SensorID    string    `json:"sensor_id,omitempty"`
	SensorType  string    `json:"sensor_type"`
	Description string    `json:"description"`
}

func main() {
	http.HandleFunc("/health", handleHealth)
	http.HandleFunc("/temperature", handleTemperatureByLocation)
	http.HandleFunc("/temperature/", handleTemperatureBySensorID)

	log.Println("temperature-api started on :8081")
	log.Fatal(http.ListenAndServe(":8081", nil))
}

func handleHealth(w http.ResponseWriter, _ *http.Request) {
	w.WriteHeader(http.StatusOK)
	_, _ = w.Write([]byte("ok"))
}

func handleTemperatureByLocation(w http.ResponseWriter, r *http.Request) {
	location := r.URL.Query().Get("location")
	if location == "" {
		http.Error(w, "location is required", http.StatusBadRequest)
		return
	}

	writeTemperature(w, location, "")
}

func handleTemperatureBySensorID(w http.ResponseWriter, r *http.Request) {
	sensorID := strings.TrimPrefix(r.URL.Path, "/temperature/")
	if sensorID == "" {
		http.Error(w, "sensor id is required", http.StatusBadRequest)
		return
	}

	writeTemperature(w, "sensor-"+sensorID, sensorID)
}

func writeTemperature(w http.ResponseWriter, location string, sensorID string) {
	w.Header().Set("Content-Type", "application/json")

	response := temperatureResponse{
		Value:       randomTemperature(),
		Unit:        "C",
		Timestamp:   time.Now().UTC(),
		Location:    location,
		Status:      "active",
		SensorID:    sensorID,
		SensorType:  "temperature",
		Description: "Random temperature value from remote sensor simulator",
	}

	if err := json.NewEncoder(w).Encode(response); err != nil {
		http.Error(w, "failed to encode response", http.StatusInternalServerError)
	}
}

func randomTemperature() float64 {
	return math.Round((15+rand.Float64()*15)*10) / 10
}
