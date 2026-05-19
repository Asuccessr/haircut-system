# HairCutView 前端接口对齐文档（给后端联调）

> 生成来源：当前前端 `src/api` 实际代码  
> 更新时间：2026-04-15  
> 目标：后端按此文档进行集合开发与联调

## 1. 全局约定

### 1.1 网关与前缀
- 前端统一请求前缀：`/api`
- 本地开发代理：`/api` -> `http://localhost:10010`（不去前缀）
- 即：前端请求 `/api/user/login`，网关收到的也是 `/api/user/login`

### 1.2 鉴权
- 请求头：`Authorization: Bearer <token>`
- 前端会在本地 `localStorage` 读取登录态并自动注入请求头
- 401/403 会触发全局回登录逻辑

### 1.3 统一响应结构（建议）
```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

### 1.4 错误模型（前端已实现）
- 前端按以下字段处理错误：
  - `status`（HTTP 状态码）
  - `code`（业务码）
  - `message`（错误消息）
- 对于“商家是否注册”分流，前端依赖：
  - `status=404` 或 `code=404` 代表“未注册商家”

### 1.5 特殊 Content-Type
- `POST /api/merchant/add` 当前按 `application/x-www-form-urlencoded` 提交

---

## 2. 已真实接入接口（当前可联调）

## 2.1 用户认证

### `POST /api/user/register`
- 描述：用户注册
- 鉴权：否
- 请求体（JSON）：
```json
{
  "username": "string",
  "nickname": "string",
  "phone": "string?",
  "email": "string?",
  "passwordHash": "string",
  "avatar": "string?",
  "gender": 0
}
```
- 返回：`ApiResponse<null>`

### `POST /api/user/login`
- 描述：用户登录
- 鉴权：否
- 请求体（JSON）：
```json
{
  "username": "string?",
  "phone": "string?",
  "email": "string?",
  "passwordHash": "string"
}
```
- 账号字段规则：`username/phone/email` 三选一
- 返回（前端兼容两种）：
  - `ApiResponse<string>`（`data` 直接是 token）
  - `ApiResponse<{ token: string; userId?: number }>`
- 前端期望最终稳定为：`data.token + data.userId`

## 2.2 商家入驻

### `GET /api/merchant/info?userId={id}`
- 描述：根据用户 ID 查询商家信息（用于“商家入驻分流”）
- 鉴权：是
- 查询参数：
  - `userId`: `number | string`
- 成功返回：`ApiResponse<MerchantInfo>`
- 未注册语义：返回 `404`（HTTP 或业务 code=404）

`MerchantInfo` 结构：
```json
{
  "id": 1,
  "userId": 1001,
  "shopName": "string",
  "shopLogo": "string?",
  "contactName": "string",
  "contactPhone": "string",
  "shopAddress": "string",
  "businessHours": "string",
  "description": "string?",
  "reviewStatus": "string?",
  "merchantStatus": 1,
  "createdAt": "string?",
  "updatedAt": "string?"
}
```

### `POST /api/merchant/add`
- 描述：商家注册
- 鉴权：是
- 请求体：`application/x-www-form-urlencoded`
  - `shopName` 必填
  - `shopLogo` 可选
  - `contactName` 必填
  - `contactPhone` 必填
  - `shopAddress` 必填
  - `businessHours` 必填
  - `description` 可选
- 返回：HTTP 2xx 视为成功（当前前端不强依赖固定 `ApiResponse<T>`）

---

## 3. 前端已定义但后端未接入接口（当前为占位，调用会抛未接入错误）

> 以下函数已在前端 API 层定义，签名已稳定；目前调用会抛 `NotImplementedApiError`。  
> 建议后端按“建议路径”实现，前端无需改调用层。

| 前端函数 | 方法 | 建议路径 | 请求参数/体 | 响应 data 类型 |
|---|---|---|---|---|
| `getHomeIndex` | GET | `/api/home/index` | 无 | `HomeIndexData` |
| `getServiceCategories` | GET | `/api/service-categories` | 无 | `ServiceCategory[]` |
| `getServices` | GET | `/api/services` | `ServiceQuery`（query） | `PagedResult<ServiceSummary>` |
| `getServiceDetail` | GET | `/api/services/{serviceId}` | path: `serviceId` | `ServiceDetail \| null` |
| `getServiceReviews` | GET | `/api/services/{serviceId}/reviews` | path: `serviceId` | `ReviewSummary[]` |
| `getMerchantPortfolio` | GET | `/api/merchant/{merchantId}/portfolio` | path: `merchantId` | `PortfolioItem[]` |
| `getAvailableSlots` | GET | `/api/services/{serviceId}/available-slots` | path: `serviceId`, query: `date` | `AvailableSlot[]` |
| `getCouponsByMerchant` | GET | `/api/coupons/available` | query: `merchantId?` | `CouponSummary[]` |
| `previewOrder` | POST | `/api/orders/preview` | `BookingDraft` | `OrderPreview` |
| `createOrder` | POST | `/api/orders/create` | `BookingDraft` | `OrderSummary` |
| `payOrder` | POST | `/api/orders/pay` | `{ orderId }` | `{ orderId, success, paidAt }` |
| `getChatSessions` | GET | `/api/chat/sessions` | 无 | `ChatSession[]` |
| `getChatMessages` | GET | `/api/chat/messages` | query: `sessionId` | `ChatMessage[]` |
| `createChatSession` | POST | `/api/chat/session/create` | `{ merchantId, serviceId? }` | `ChatSession` |
| `sendChatMessage` | POST | `/api/chat/message/send` | `{ sessionId, content }` | `ChatMessage[]` |
| `getUserProfile` | GET | `/api/user/profile` | 无 | `UserProfile` |
| `updateUserProfile` | PUT | `/api/user/profile` | `Partial<UserProfile>` | `UserProfile` |
| `getMyOrders` | GET | `/api/orders/my` | 无 | `OrderSummary[]` |
| `getMyCoupons` | GET | `/api/user/coupons` | 无 | `CouponSummary[]` |
| `getMyAiRecords` | GET | `/api/user/ai-records` | 无 | `AIRecord[]` |
| `getMyAppointments` | GET | `/api/appointments/my` | 无 | `AppointmentRecord[]` |
| `getMerchantOverview` | GET | `/api/merchant/dashboard/overview` | 无 | `MerchantDashboardData` |
| `getMerchantServices` | GET | `/api/merchant/services` | 无 | `ServiceSummary[]` |
| `saveMerchantService` | POST | `/api/merchant/services` | `MerchantServiceInput` | `void`（前端不依赖 body） |
| `deleteMerchantService` | DELETE | `/api/merchant/services/{id}` | path: `id` | `void` |
| `getMerchantCoupons` | GET | `/api/merchant/coupons` | 无 | `CouponSummary[]` |
| `getMerchantOrders` | GET | `/api/merchant/orders` | 无 | `OrderSummary[]` |
| `updateMerchantOrderStatus` | POST | `/api/merchant/orders/update-status` | `{ orderId, status }` | `void` |
| `getMerchantChatSessions` | GET | `/api/merchant/chat/sessions` | 无 | `ChatSession[]` |
| `getMerchantProfile` | GET | `/api/merchant/profile` | 无 | `MerchantProfile` |
| `updateMerchantProfile` | PUT | `/api/merchant/profile` | `MerchantProfile` | `MerchantProfile` |
| `getAdminOverview` | GET | `/api/admin/overview` | 无 | `AdminDashboardData` |
| `getAdminUsers` | GET | `/api/admin/users` | 无 | `AdminUserRow[]` |
| `getAdminMerchants` | GET | `/api/admin/merchants` | 无 | `AdminMerchantRow[]` |
| `getAdminServices` | GET | `/api/admin/services` | 无 | `AdminServiceRow[]` |
| `getAdminOrders` | GET | `/api/admin/orders` | 无 | `OrderSummary[]` |
| `updateAdminEntityStatus` | POST | `/api/admin/entity/status` | `{ id, status }` | `void` |
| `getPlatformSettings` | GET | `/api/admin/settings` | 无 | `PlatformSettings` |
| `savePlatformSettings` | PUT | `/api/admin/settings` | `PlatformSettings` | `PlatformSettings` |
| `getAiEntryContent` | GET | `/api/ai/entry-content` | 无 | `{ title, steps, privacyNote }` |

---

## 4. 关键 DTO（后端实现时建议直接复用）

### 4.1 `ServiceQuery`
```json
{
  "keyword": "string?",
  "category": "string?",
  "homeService": true,
  "merchantId": "string?",
  "sort": "popular|price_asc|price_desc|rating",
  "page": 1,
  "pageSize": 10
}
```

### 4.2 `BookingDraft`
```json
{
  "serviceId": "string",
  "merchantId": "string",
  "date": "YYYY-MM-DD",
  "time": "HH:mm",
  "deliveryMode": "in_store|home",
  "address": "string",
  "couponId": "string?",
  "note": "string",
  "paymentMethod": "wechat|alipay|card"
}
```

### 4.3 `MerchantServiceInput`
```json
{
  "id": "string?",
  "name": "string",
  "price": 199,
  "durationMinutes": 60,
  "supportsHomeService": true,
  "highlight": "string"
}
```

### 4.4 `PlatformSettings`
```json
{
  "featuredBanner": "string",
  "customerSupport": "string",
  "onboardingNotice": "string"
}
```

---

## 5. 联调优先级建议（可选）

1. 先打通：`/services`、`/services/{id}`、`/orders/preview`、`/orders/create`、`/chat/sessions`
2. 再打通：个人中心 6 个接口
3. 最后打通：商家后台与管理后台接口

