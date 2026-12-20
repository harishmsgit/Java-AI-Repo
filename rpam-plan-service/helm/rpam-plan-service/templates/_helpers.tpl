{{- define "app.name" -}}{{ .Chart.Name }}{{- end -}}
{{- define "app.labels" -}}
app.kubernetes.io/name: {{ include "app.name" . }}
app.kubernetes.io/part-of: retirement-plan
app.kubernetes.io/version: {{ .Values.image.tag | quote }}
environment: {{ .Values.environment }}
{{- end -}}
