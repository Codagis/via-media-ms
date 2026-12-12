param([Parameter(Mandatory = $true)][string]$Query)

# Le um card do quadro Via Media pela API do Trello, com as chaves das variaveis de utilizador TRELLO_KEY e TRELLO_TOKEN.
# Uso: powershell -NoProfile -File .claude/trello-card.ps1 "T-01.03 Back"   ou   "<link do card>"
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$key = [Environment]::GetEnvironmentVariable('TRELLO_KEY', 'User')
$token = [Environment]::GetEnvironmentVariable('TRELLO_TOKEN', 'User')
if (-not $key -or -not $token) { Write-Output 'Faltam as variaveis de utilizador TRELLO_KEY e TRELLO_TOKEN.'; exit 1 }
$headers = @{ Authorization = "OAuth oauth_consumer_key=`"$key`", oauth_token=`"$token`"" }
$api = 'https://api.trello.com/1'

function Get-Trello([string]$path) {
  try { return Invoke-RestMethod -Uri ($api + $path) -Headers $headers }
  catch { Write-Output ('Erro do Trello em ' + $path.Split('?')[0] + ': ' + $_.ErrorDetails.Message); exit 1 }
}
function Get-Normalized([string]$s) {
  $plain = -join ($s.Normalize([Text.NormalizationForm]::FormD).ToCharArray() |
      Where-Object { [Globalization.CharUnicodeInfo]::GetUnicodeCategory($_) -ne 'NonSpacingMark' })
  return (($plain.ToLower() -replace '[^a-z0-9.]+', ' ').Trim())
}

$id = $null
if ($Query -match 'trello\.com/c/([A-Za-z0-9]+)') { $id = $Matches[1] }
if (-not $id) {
  $words = (Get-Normalized $Query) -split ' '
  $cards = Get-Trello '/boards/8AOasmMi/cards?fields=name,shortLink'
  $found = @($cards | Where-Object {
      $name = Get-Normalized $_.name
      @($words | Where-Object { -not $name.Contains($_) }).Count -eq 0
    })
  if ($found.Count -ne 1) { Write-Output ('Ambiguo ou nao encontrado: ' + (($found | ForEach-Object { $_.name }) -join ' | ')); exit 0 }
  $id = $found[0].shortLink
}

$c = Get-Trello "/cards/$($id)?fields=name,desc,shortUrl&list=true&checklists=all&actions=commentCard&actions_limit=20"
Write-Output "# $($c.name)"
Write-Output "Lista: $($c.list.name) - $($c.shortUrl)"
Write-Output ''
Write-Output $c.desc
foreach ($cl in $c.checklists) {
  Write-Output ''
  Write-Output "## Checklist: $($cl.name)"
  foreach ($it in $cl.checkItems) { $mark = ' '; if ($it.state -eq 'complete') { $mark = 'x' }; Write-Output "- [$mark] $($it.name)" }
}
Write-Output ''
Write-Output '## Comentarios'
foreach ($a in $c.actions) { Write-Output "[$($a.date.Substring(0,10)) $($a.memberCreator.fullName)] $($a.data.text)"; Write-Output '---' }
