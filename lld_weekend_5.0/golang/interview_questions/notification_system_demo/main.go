// =====================================================================
// TOPIC: Notification system (LLD interview question).
// Clients submit NotificationRequests; a worker goroutine pulls them from
// a queue, renders the template, looks up the user's channel preferences
// and hands each Notification to the dispatcher. Channels (Email, SMS,
// Push) are extensible, and retryChannel is a decorator adding retries.
// Duplicate request ids are ignored.
//
// Go note: Java's worker thread + BlockingQueue become a goroutine reading
// from a buffered channel (closing it replaces the STOP sentinel);
// EnumSet order comes from iterating a fixed channel-type slice. Unknown
// templates are returned as errors instead of exceptions.
// =====================================================================

package main

import (
	"errors"
	"fmt"
	"strings"
	"sync"
)

type ChannelType int

const (
	Email ChannelType = iota
	SMS
	Push
)

var allChannelTypes = []ChannelType{Email, SMS, Push}

func (c ChannelType) String() string {
	return [...]string{"EMAIL", "SMS", "PUSH"}[c]
}

type NotificationRequest struct {
	RequestID  string
	ClientID   string
	UserID     string
	TemplateID string
	Params     map[string]string
}

type Notification struct {
	UserID      string
	Message     string
	ChannelType ChannelType
}

type NotificationChannel interface {
	Type() ChannelType
	SendNotification(n Notification) bool
}

type emailChannel struct{}

func (emailChannel) Type() ChannelType { return Email }
func (emailChannel) SendNotification(n Notification) bool {
	fmt.Printf("  [EMAIL] to %s: %s\n", n.UserID, n.Message)
	return true
}

type smsChannel struct{}

func (smsChannel) Type() ChannelType { return SMS }
func (smsChannel) SendNotification(n Notification) bool {
	fmt.Printf("  [SMS] to %s: %s\n", n.UserID, n.Message)
	return true
}

// Fails the first `failures` attempts to demonstrate the retry decorator
type pushChannel struct {
	failures int
}

func (p *pushChannel) Type() ChannelType { return Push }
func (p *pushChannel) SendNotification(n Notification) bool {
	if p.failures > 0 {
		p.failures--
		fmt.Printf("  [PUSH] to %s failed\n", n.UserID)
		return false
	}
	fmt.Printf("  [PUSH] to %s: %s\n", n.UserID, n.Message)
	return true
}

// Decorator: retries the wrapped channel up to maxAttempts times
type retryChannel struct {
	channel     NotificationChannel
	maxAttempts int
}

func (r *retryChannel) Type() ChannelType { return r.channel.Type() }
func (r *retryChannel) SendNotification(n Notification) bool {
	for attempt := 1; attempt <= r.maxAttempts; attempt++ {
		if r.channel.SendNotification(n) {
			return true
		}
		fmt.Printf("  retry %d/%d for %s\n", attempt, r.maxAttempts, r.channel.Type())
	}
	return false
}

type TemplateRepository struct {
	templates map[string]string
}

func NewTemplateRepository() *TemplateRepository {
	return &TemplateRepository{templates: map[string]string{}}
}

func (t *TemplateRepository) AddTemplate(id, template string) {
	t.templates[id] = template
}

func (t *TemplateRepository) Render(id string, params map[string]string) (string, error) {
	message, ok := t.templates[id]
	if !ok {
		return "", errors.New("Unknown template: " + id)
	}
	for key, value := range params {
		message = strings.ReplaceAll(message, "{"+key+"}", value)
	}
	return message, nil
}

type UserPreferenceRepository struct {
	mu          sync.RWMutex
	preferences map[string]map[ChannelType]bool
}

func NewUserPreferenceRepository() *UserPreferenceRepository {
	return &UserPreferenceRepository{preferences: map[string]map[ChannelType]bool{}}
}

func (u *UserPreferenceRepository) SetPreferences(userID string, channels ...ChannelType) {
	u.mu.Lock()
	defer u.mu.Unlock()
	set := map[ChannelType]bool{}
	for _, c := range channels {
		set[c] = true
	}
	u.preferences[userID] = set
}

func (u *UserPreferenceRepository) GetPreferences(userID string) []ChannelType {
	u.mu.RLock()
	defer u.mu.RUnlock()
	set, ok := u.preferences[userID]
	if !ok {
		return []ChannelType{Email}
	}
	var result []ChannelType
	for _, c := range allChannelTypes {
		if set[c] {
			result = append(result, c)
		}
	}
	return result
}

type NotificationDispatcher struct {
	channels map[ChannelType]NotificationChannel
}

func NewNotificationDispatcher() *NotificationDispatcher {
	return &NotificationDispatcher{channels: map[ChannelType]NotificationChannel{}}
}

func (d *NotificationDispatcher) RegisterChannel(c NotificationChannel) {
	d.channels[c.Type()] = c
}

func (d *NotificationDispatcher) Send(n Notification) {
	channel, ok := d.channels[n.ChannelType]
	if !ok {
		fmt.Printf("  No channel registered for %s\n", n.ChannelType)
		return
	}
	if !channel.SendNotification(n) {
		fmt.Printf("  Giving up on %s for %s\n", n.ChannelType, n.UserID)
	}
}

type NotificationService struct {
	templates   *TemplateRepository
	preferences *UserPreferenceRepository
	dispatcher  *NotificationDispatcher
	queue       chan NotificationRequest
	mu          sync.Mutex
	processed   map[string]bool
	done        sync.WaitGroup
}

func NewNotificationService(t *TemplateRepository, p *UserPreferenceRepository, d *NotificationDispatcher) *NotificationService {
	return &NotificationService{
		templates:   t,
		preferences: p,
		dispatcher:  d,
		queue:       make(chan NotificationRequest, 100),
		processed:   map[string]bool{},
	}
}

func (s *NotificationService) Start() {
	s.done.Add(1)
	go s.notificationProcessor()
}

func (s *NotificationService) SubmitNotification(r NotificationRequest) {
	s.mu.Lock()
	if s.processed[r.RequestID] {
		s.mu.Unlock()
		fmt.Printf("Duplicate request ignored: %s\n", r.RequestID)
		return
	}
	s.processed[r.RequestID] = true
	s.mu.Unlock()
	s.queue <- r
}

func (s *NotificationService) notificationProcessor() {
	defer s.done.Done()
	for r := range s.queue {
		fmt.Printf("Processing %s from %s\n", r.RequestID, r.ClientID)
		message, err := s.templates.Render(r.TemplateID, r.Params)
		if err != nil {
			fmt.Printf("Error: %s\n", err.Error())
			continue
		}
		for _, c := range s.preferences.GetPreferences(r.UserID) {
			s.dispatcher.Send(Notification{UserID: r.UserID, Message: message, ChannelType: c})
		}
	}
}

func (s *NotificationService) Shutdown() {
	close(s.queue)
	s.done.Wait()
}

func main() {
	templates := NewTemplateRepository()
	templates.AddTemplate("WELCOME", "Welcome {name}!")
	templates.AddTemplate("OTP", "Your OTP is {otp}")

	preferences := NewUserPreferenceRepository()
	preferences.SetPreferences("alice", Email, SMS)
	preferences.SetPreferences("bob", Push)

	dispatcher := NewNotificationDispatcher()
	dispatcher.RegisterChannel(&retryChannel{channel: emailChannel{}, maxAttempts: 3})
	dispatcher.RegisterChannel(&retryChannel{channel: smsChannel{}, maxAttempts: 3})
	dispatcher.RegisterChannel(&retryChannel{channel: &pushChannel{failures: 2}, maxAttempts: 3})

	service := NewNotificationService(templates, preferences, dispatcher)

	service.SubmitNotification(NotificationRequest{"r1", "app-1", "alice", "WELCOME", map[string]string{"name": "Alice"}})
	service.SubmitNotification(NotificationRequest{"r2", "app-1", "bob", "OTP", map[string]string{"otp": "4821"}})
	service.SubmitNotification(NotificationRequest{"r2", "app-1", "bob", "OTP", map[string]string{"otp": "4821"}})
	service.SubmitNotification(NotificationRequest{"r3", "app-2", "carol", "WELCOME", map[string]string{"name": "Carol"}})

	service.Start()
	service.Shutdown()
}
