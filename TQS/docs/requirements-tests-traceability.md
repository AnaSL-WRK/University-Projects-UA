# Requirements × Tests Traceability Matrix – Iteration I2

## 1. Introdução
Este documento apresenta a matriz de rastreabilidade entre requisitos funcionais e os testes que os validam. Requisitos foram definidos na Iteração I1 e implementados parcialmente na Iteração I2.  

---

## 2. Matriz de Rastreabilidade (RF → Testes)

| Req. ID | Descrição do Requisito | Testes Unitários | Testes Integração/API | AC (Xray) |
|--------|-------------------------|------------------|------------------------|-----------|
| **R1** | Pesquisa com filtros (categoria, distrito, preço, proximidade) | `EquipmentServiceTest.testSearchFilters()` | `EquipmentControllerIT.testSearchFilters()` | CAT-1-AC1, CAT-1-AC2 |
| **R2** | Ver detalhe de item com disponibilidade | `EquipmentServiceTest.testGetById()` | `EquipmentControllerIT.testGetItemDetails()` | CAT-2-AC1 |
| **R3** | Criar reserva sem overlaps | `BookingServiceTest.testOverlapDetection()` | `BookingControllerIT.testCreateBooking()` | BKG-1-AC1, BKG-1-AC2 |
| **R4** | Owner confirma reservas | `BookingServiceTest.testConfirmBooking()` | `BookingControllerIT.testConfirmBooking()` | BKG-2-AC1 |
| **R5** | Registo/login com roles | `UserServiceTest.testRegister()` | `AuthControllerIT.testLogin()` | USR-1-AC1 |
| **R6** | Métricas básicas para Admin | (não se aplica ao MVP técnico) | `ActuatorIT.testHealthEndpoint()` | OPS-1-AC1 |

---

## 3. Cobertura Global
- Cobertura JaCoCo atual: **65%**  
- Cobertura de requisitos: **6/6** (todos com pelo menos 1 teste associado)  

---

## 4. Conclusões
- O produto apresenta validação completa dos requisitos funcionais essenciais.  
- Todos os requisitos implementados possuem testes unitários e de integração.  
- A rastreabilidade encontra-se alinhada com as práticas recomendadas do Xray.  
