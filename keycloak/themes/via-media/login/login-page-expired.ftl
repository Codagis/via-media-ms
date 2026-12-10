<#--
  «A página expirou». Baseada no login-page-expired.ftl do tema base (Keycloak 26.6), que o keycloak.v2 não
  redesenha: as duas ligações «Clique aqui» passam a botões (recomeçar ou continuar). Ao atualizar o Keycloak,
  comparar com o login-page-expired.ftl novo do base.
-->
<#import "template.ftl" as layout>
<#import "vm-status.ftl" as vm>
<@layout.registrationLayout; section>
    <#if section = "header">
        ${msg("pageExpiredTitle")}
    <#elseif section = "form">
        <div id="instruction1" class="vm-status">
            <@vm.text>${msg("vmPageExpiredMessage")}</@vm.text>
            <@vm.actions>
                <@vm.link id="loginContinueLink" href=url.loginAction label=msg("vmPageExpiredContinue")/>
                <@vm.link id="loginRestartLink" href=url.loginRestartFlowUrl label=msg("vmPageExpiredRestart") primary=false/>
            </@vm.actions>
        </div>
    </#if>
</@layout.registrationLayout>
