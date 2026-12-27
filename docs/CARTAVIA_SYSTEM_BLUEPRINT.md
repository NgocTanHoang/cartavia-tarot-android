# CARTAVIA
## A Journey Through the Cards

**Kiến trúc hệ thống và quy trình phát triển Android** · Bản thiết kế 01 · 27.12.2026

[Lộ trình](#road) · [Hệ thống](#sys) · [Backend](#api) · [Dữ liệu](#data) · [Luận giải](#engine) · [SLM](#slm) · [Artwork](#art) · [Giao diện](#ui) · [Kiểm thử](#qa) · [Phát hành](#release)

**Quyết định kiến trúc.** Người dùng có thể mở ứng dụng lần đầu, xác nhận điều khoản, xem đủ 78 lá, trải bài, đọc và lưu nhật ký ở chế độ máy bay. Kotlin kiểm soát nội dung diễn giải. Mất kết nối, thiếu tranh hoặc thiếu model đều phải có phương án tiếp tục.

Tài liệu tổng hợp báo cáo CARTAVIA G0–G4.10.3, R0–R3.0.1 và log pilot do chủ dự án cung cấp. Chưa đối chiếu trực tiếp mã nguồn nhánh local. Tên bảng hiện hữu lấy từ báo cáo. Trường, quan hệ, API và tiêu chí nghiệm thu mới là đề xuất triển khai, cần đối chiếu schema xuất từ Room trước khi sửa code.

| Ký hiệu | Phạm vi |
|---|---|
| **Đã có** | Chức năng được mô tả trong báo cáo. Chưa tái chạy kiểm thử trong phiên lập tài liệu. |
| **Nghiên cứu** | SemanticContentPlan, dữ liệu huấn luyện, Gemma và llama.cpp trên nhánh riêng. |
| **Đề xuất** | Thiết kế đích, backend G5, quy tắc vận hành và các kiểm thử cần bổ sung. |

## 01 · Lộ trình từ dự án trống đến bản phát hành {#road}

| Bước | Triển khai theo thứ tự | Bằng chứng hoàn thành |
|---|---|---|
| 01 | Chốt phạm vi 16+, quyền riêng tư, tiếng Việt, bộ bài và các tình huống hỗ trợ | Danh sách luồng chính, lỗi và dữ liệu được phép rời thiết bị |
| 02 | Tạo Android project, Gradle Kotlin DSL, Compose, Hilt, các cấu hình debug và release | Cả hai cấu hình biên dịch, bản phát hành không phụ thuộc model |
| 03 | Chốt interface repository, engine và API tùy chọn. Dùng bản giả lập backend khi phát triển | App khởi động khi chưa có máy chủ |
| 04 | Xây schema JSON, Room, DataStore, trình đọc asset và kiểm tra phiên bản | Đọc đủ 78 ID, nâng cấp DB giữ nguyên nhật ký |
| 05 | Dựng theme, font, frame, màn điều khoản, Home và Collection | Chuyển theme giữ màu tranh, chọn lá mở đúng chi tiết |
| 06 | Xây máy trạng thái trải bài, lọc đầu vào, xào, cắt, rút, lật | Một phiên có đúng một kết quả rút, tái tạo màn hình vẫn giữ nguyên |
| 07 | Xây luật, lọc nội dung, tổng hợp từng trải và kiểm tra đầu ra | Có bài đọc hợp lệ ở chế độ máy bay |
| 08 | Hoàn thiện nhật ký, cài đặt và phục hồi trạng thái | Lưu, mở lại, sửa ghi chú và xóa theo đúng ý người dùng |
| 09 | Sản xuất tranh song song từ bước 04, duyệt theo lô | Hai WebP mỗi lá, manifest và ảnh hiển thị khớp nhau |
| 10 | Thử SLM riêng. Chỉ mở G5 khi cần dịch vụ trực tuyến | So sánh có đối chứng, có thể tắt từng tính năng |
| 11 | Chạy hồi quy, hiệu năng thiết bị, R8, beta và phát hành theo đợt | Hồ sơ bản dựng, danh sách lỗi còn lại và phương án quay lui |

**Điểm bắt đầu của repo hiện tại.** Giữ phần đã làm ở G0–G4. Tập trung vào lỗi dữ liệu, artwork, trải nghiệm trên máy thật và kiểm chứng LoRA. Các bước 01–08 là bản đồ để rà soát và bảo trì.

## 02 · Ranh giới hệ thống {#sys}

```dot
digraph system {
user [label="Người dùng • 16+"]
subgraph cluster_phone {
label="ANDROID  •  hoạt động ngoại tuyến"
ui [label="Jetpack Compose\nHome • Reading • Collection • Journal"]
vm [label="ViewModel • UDF\nStateFlow + sự kiện"]
safe [label="CrisisKeywordFilter",fillcolor="#dbe4d0"]
help [label="Hỗ trợ tại chỗ\nDừng phiên đọc",fillcolor="#dbe4d0"]
core [label="ShuffleEngine + SpreadEngine\nContextBuilder + ExpertRuleEngine"]
router [label="AiProviderRouter\nChế độ + khả dụng"]
local [label="Kotlin • V2.3\nMặc định",fillcolor="#ead9bb"]
slm [label="Gemma 270M\nNghiên cứu",style="rounded,dashed"]
check [label="Kiểm định nội dung\nKết quả hợp lệ"]
db [label="Room v4\nNhật ký • đồng ý"]
pref [label="DataStore\nTheme • tùy chọn"]
assets [label="JSON • WebP\nKnowledge Base"]
ui -> vm -> safe
safe -> help [label="nguy cơ"]
safe -> core [label="qua lọc"]
assets -> core
core -> router
pref -> router
router -> local
router -> slm [style=dashed]
local -> check
slm -> check [style=dashed]
check -> db [label="khi chọn lưu"]
check -> ui [label="qua ViewModel",constraint=false]
}
user -> ui
api [label="Backend proxy G5\nChỉ khi đồng ý",style="rounded,dashed"]
cloud [label="Nhà cung cấp AI"]
router -> api [style=dashed,label="tùy chọn"]
api -> cloud [dir=both,style=dashed]
api -> check [style=dashed]
}
```

**Cách đọc sơ đồ.** Mũi tên biểu diễn luồng xử lý. Nét đứt chỉ nhánh nghiên cứu hoặc dịch vụ tùy chọn. Collection đọc thẳng kho bài qua repository. Journal dùng Room qua repository. Hai màn này không cần chạy qua bộ luận giải.

### Bố cục mã nguồn và trách nhiệm

| Lớp | Công nghệ và thành phần | Quy tắc phụ thuộc |
|---|---|---|
| presentation | Compose Material 3, Navigation Compose type-safe, ViewModel, StateFlow | UI gửi sự kiện và hiển thị UiState. Tránh gọi mạng hoặc DAO trong Composable. |
| domain | Kotlin, model, use case, ShuffleEngine, ReadingInterpreter, validator | Chứa quy tắc nghiệp vụ. Khai báo interface để thay bộ nhớ và nhà cung cấp. |
| data | Room, DataStore Preferences, kotlinx.serialization, OkHttp, trình đọc assets | Ánh xạ JSON, DTO và entity sang domain. Phân biệt lỗi dữ liệu, mạng và hủy tác vụ. |
| core | Token giao diện, định danh, tiện ích dùng chung, cấu hình | Giữ phụ thuộc một chiều. Tách mã Android khỏi các phép tính thuần Kotlin. |
| DI | Dagger Hilt | Cấp DB và HTTP client dùng chung, ViewModel theo vòng đời màn hoặc graph. |
| nghiên cứu | Python, PyTorch, Transformers, PEFT, Kaggle hoặc Colab | Lưu ở research/cartavia-slm. APK release hiện tại tách khỏi trọng số và runtime thử nghiệm. |

```dot
digraph layers {
view [label="Composable\ncollectAsStateWithLifecycle"]
vm [label="ReadingViewModel\nNhận event • phát UiState"]
use [label="Use case\nRút • luận giải • lưu"]
port [label="Interface domain\nCardRepository • JournalRepository\nReadingInterpreter"]
impl [label="Triển khai data\nDAO • asset loader • HTTP"]
hilt [label="Hilt modules"]
view -> vm [label="event"]
vm -> view [label="UiState"]
vm -> use -> port
impl -> port [label="triển khai"]
hilt -> impl [label="khởi tạo"]
}
```

## 03 · Backend và giao thức G5 {#api}

**Đã có theo báo cáo.** App có client proxy, OkHttp, cơ chế dự phòng và lớp theo dõi quota. Việc có client chưa xác nhận máy chủ đã vận hành. Các bản thử Gemini trực tiếp cần được cách ly khỏi release. Không cố định tên model chưa được xác minh trong ứng dụng.

**Đề xuất G5.** Bắt đầu bằng một dịch vụ Kotlin Ktor và PostgreSQL. Có thể triển khai dưới dạng container. Tách theo chức năng trong cùng dịch vụ, dùng cấu hình phía máy chủ để đổi nhà cung cấp và tắt nhanh tính năng. G5 không nằm trên đường khởi động app.

```dot
digraph backend {
app [label="Android • Deep Reading"]
api [label="Ktor API\nXác thực • hạn mức • phiên bản"]
req [label="Yêu cầu có requestId\nKiểm tra quyền và dữ liệu"]
ledger [label="PostgreSQL\nTài khoản • yêu cầu • sổ credits"]
policy [label="Lọc đầu vào • tạo prompt"]
provider [label="Adapter nhà cung cấp AI\nTimeout • dự phòng có giới hạn"]
output [label="Kiểm tra JSON và an toàn"]
play [label="Google Play"]
verify [label="Xác minh giao dịch"]
app -> api -> req -> policy -> provider -> output
req -> ledger [dir=both,label="giữ chỗ"]
output -> ledger [label="chốt hoặc hoàn"]
output -> app [label="kết quả",constraint=false]
app -> play [label="mua"]
app -> verify [label="purchaseToken"]
verify -> play [dir=both,label="đối soát"]
verify -> ledger [label="ghi có một lần"]
}
```

### Hợp đồng API đề xuất

| Phương thức và đường dẫn | Dữ liệu vào | Phản hồi và xử lý lỗi |
|---|---|---|
| POST /v1/readings | requestId, phiên bản plan, ngôn ngữ, focus, lá, vị trí, chiều và ngữ nghĩa tối thiểu | 200 trả synthesis đã duyệt hoặc 202 trả ID nếu đang xử lý. Lặp cùng ID và nội dung trả cùng trạng thái. |
| GET /v1/readings/{id} | ID thuộc người đang đăng nhập | Trả trạng thái và kết quả còn hạn. Không trả dữ liệu người khác. |
| POST /v1/purchases/verify | productId, purchaseToken | Xác minh phía máy chủ, trả trạng thái giao dịch và số dư. |
| GET /v1/credits | Phiên đăng nhập | Số dư khả dụng, đang giữ và phiên bản sổ giao dịch. |
| DELETE /v1/account | Phiên đã xác thực lại | Theo dõi yêu cầu xóa. Tách vòng đời dữ liệu máy chủ với bản lưu trên máy. |

Ví dụ tối giản cho một lá. Tên trường ở đây là hợp đồng đề xuất, chưa phải API đang chạy.

```json
{
  "requestId": "read_demo_001",
  "schemaVersion": "1.1.0",
  "locale": "vi-VN",
  "focus": "CAREER",
  "spread": "ONE",
  "cards": [
    {"id": "pentacles_08", "orientation": "UPRIGHT", "position": 0}
  ],
  "intent": "SKILL_DEVELOPMENT",
  "kbVersion": "2.3.0"
}
```

```json
{
  "requestId": "read_demo_001",
  "status": "completed",
  "synthesis": "Eight of Pentacles gợi ý chọn một kỹ năng bạn muốn rèn thêm. Một bài tập nhỏ có thể giúp bạn nhận ra phần nào đã tiến bộ và phần nào còn cần thực hành.",
  "source": "ONLINE",
  "schemaVersion": "1.1.0"
}
```

- **Quyền riêng tư.** Mặc định giữ câu hỏi, ghi chú và nhật ký tại máy. Nêu rõ dữ liệu gửi trước khi dùng online. Nếu máy chủ không có đúng phiên bản KB, trả lỗi tương thích hoặc dùng gói ý nghĩa tối thiểu đã cho phép. Không đưa khóa sản xuất vào APK.
- **Lỗi.** 401 yêu cầu xác thực lại khi người dùng muốn tiếp tục online. 409 cho cùng ID nhưng nội dung khác. 422 cho dữ liệu sai. 429 hoặc 503 kích hoạt khoảng nghỉ, theo báo cáo hiện tại là 60 giây. Đặt giới hạn tổng thời gian, hủy yêu cầu khi thoát. Không tự đưa câu hỏi riêng tư sang online.
- **Sổ credits.** Mỗi giao dịch mua có purchaseToken duy nhất. Xác minh với Google trước khi cấp quyền. Mua đang chờ chưa cấp credits. Xác nhận hoặc tiêu thụ theo loại sản phẩm sau khi xử lý hợp lệ. Tham khảo [hướng dẫn Play Billing](https://developer.android.com/google/play/billing/security).
- **Chống trừ lặp.** Giao dịch DB giữ credit theo accountId và requestId. Chỉ chốt một lần khi kết quả hợp lệ đã sẵn sàng để lấy lại. Nếu thất bại, giải phóng giữ chỗ. Khi timeout sau khi gửi, tra cứu trạng thái cũ trước khi thử lại. Định kỳ đối soát các yêu cầu treo.
- **Vận hành.** Chỉ ghi thời gian, mã lỗi, phiên bản và requestId ngẫu nhiên. Không ghi prompt, token mua hàng hay văn bản nhật ký vào log. Xác định thời hạn giữ kết quả trước khi mở beta online.

## 04 · Mô hình dữ liệu {#data}

**Ba nơi lưu, ba vòng đời.** JSON và WebP đi theo bản phát hành. DataStore giữ tùy chọn. Room lưu dữ liệu cá nhân bền vững. Một phiên đang rút bài là trạng thái tạm, chỉ trở thành nhật ký sau thao tác lưu.

```dot
digraph er {
card [label="TarotCard\nPK cardId • nameEn • suit • rank"]
meaning [label="CardMeaning\ncardId + orientation\nkeywords • valence • domains"]
kg [label="CardConcept\ncardId + orientation + conceptId"]
concept [label="Concept\nconceptId • quan hệ"]
spread [label="Spread\nspreadId • tên"]
pos [label="Position\nspreadId + index • vai trò"]
read [label="ReadingSession\nreadingId • focus • scenario\nemotion • question?"]
draw [label="DrawnCard\nreadingId + index\ncardId • orientation"]
result [label="ReadingInterpretation\nsynthesis • từng lá • action\nreflection • source • versions"]
journal [label="journal_entries\nảnh chụp nội dung lúc lưu",fillcolor="#ead9bb"]
legal [label="legal_consent_log\nphiên bản • thời điểm",fillcolor="#ead9bb"]
card -> meaning [label="1 : 2"]
meaning -> kg [label="1 : N"]
concept -> kg [label="1 : N"]
spread -> pos [label="1 : N"]
spread -> read [label="1 : N"]
read -> draw [label="1 : 1 hoặc 3"]
card -> draw [label="1 : N"]
pos -> draw [label="vai trò"]
read -> result [label="0 hoặc 1"]
result -> journal [label="0 hoặc 1"]
}
```

Sơ đồ là quan hệ logic. Hai ô màu đậm là bảng Room v4 theo báo cáo. Các ô còn lại có thể là đối tượng trong bộ nhớ hoặc cấu trúc lồng trong JSON. Bảng đồng ý đứng độc lập vì không cần tạo phiên trải bài để ghi nhận đồng ý.

### Hợp đồng dữ liệu nên duy trì

| Đối tượng | Thuộc tính quan trọng | Bất biến cần kiểm tra |
|---|---|---|
| TarotCard | cardId, nameEn, arcana, suit?, rank, symbolism, imageKey | 78 ID duy nhất. Major 00–21. Minor mỗi bộ 01–14. Không dùng tên hiển thị làm khóa. |
| CardMeaning | orientation, general, love, career, coreMeaningVariants, valence | Có hai chiều. Khi Reversed chỉ lấy nội dung thuộc chiều ngược. Không tự động đổi dấu valence. |
| ReadingSession | readingId, spreadId, focus, scenarioId?, emotion?, question?, stage | Scenario thuộc focus cho phép. Không suy ra sự kiện cá nhân từ lựa chọn cảm xúc. |
| DrawnCard | cardId, orientation, positionIndex | Không trùng lá trong một phiên. Đủ số vị trí và giữ thứ tự. |
| SemanticContentPlan | schemaVersion, intent, cards, centralTheme, relationships, requiredConcepts, forbiddenConcepts | Mỗi ý quan trọng truy ngược được lá hoặc dữ kiện. Bổ sung userFacts và forbiddenClaims ở nhánh nghiên cứu. |
| ReadingInterpretation | overallSynthesis, cardSections, action, reflection, source, engineVersion, kbVersion | Mỗi phần tương ứng đúng vị trí. Nguồn phải phản ánh kết quả thực sự hiển thị. |
| JournalEntry | entryId, readingId, createdAt, readingSnapshot, note?, updatedAt | Đề xuất duy nhất theo readingId cho thao tác lưu lặp. Giữ bài cũ khi KB thay đổi. |
| LegalConsent | termsVersion, acceptedAt, quyết định nếu schema hỗ trợ | Chỉ đi qua cổng khi phiên bản yêu cầu đã được chấp thuận. |
| Preferences | themeMode, reducedMotion, providerMode | Khởi tạo theme trước khung hình đầu. Chế độ offline phải chặn đường gọi mạng. |

**Di trú dữ liệu.** Đọc schema Room đang xuất, xác nhận tên cột thực tế. Khi cần thay đổi, viết migration tường minh và thử mở DB cũ có nhật ký thật đã ẩn danh hoặc dữ liệu kiểm thử. Đặc biệt rà các bản cũ từng dùng MIND_BODY_SPIRIT cho Situation–Challenge–Advice. Giữ nhãn vị trí gốc trong snapshot. Nếu thiếu phiên bản để phân biệt, hiển thị nội dung đã lưu và tránh tự suy diễn lại.

### Kho tri thức và đường dẫn

| Nguồn | Nội dung | Kiểm tra khi biên tập |
|---|---|---|
| tarot_cards_vi.json | Danh mục, biểu tượng, ý nghĩa xuôi/ngược | 78 × 2 × 5 = 780 tổ hợp lá, chiều và lĩnh vực. Bổ sung kiểm tra ý nghĩa cho các cặp dễ nhầm. |
| spreads.json, scenarios.json | Vai trò, số lá, chủ đề và tình huống | Không lấy vị trí theo thứ tự hiển thị đã dịch. |
| combinations.json, templates_vi.json | Cặp lá, mẫu lời dẫn, câu nối | Loại placeholder chưa thay, không dùng mẫu số nhiều cho một lá. |
| card_relationships.json và các kho concept, fragment | Liên kết lá–khái niệm, luật áp dụng và loại trừ | Không có tham chiếu hỏng, giữ do_not_apply_when. |
| suggested_actions_vi.json, reflection_prompts_vi.json | Hành động và câu hỏi tự vấn | Đúng lĩnh vực, đúng tình huống, chỉ chọn nội dung đã duyệt. |

Theo báo cáo R2.3, kho bổ sung có 48 concept, 72 quan hệ, 196 fragment, 62 câu tự vấn, 90 hành động và 56 câu chuyển. Đây là ảnh chụp dữ liệu tại thời điểm báo cáo.

## 05 · Từ thao tác rút bài đến kết quả {#engine}

```dot
digraph reading {
q [label="QuestionInput • focus, scenario, cảm xúc"]
gate [label="Lọc khủng hoảng cục bộ"]
stop [label="Hỗ trợ • kết thúc luồng",fillcolor="#dbe4d0"]
pause [label="Pause & Breathe • chuẩn bị tài nguyên"]
deck [label="Xào → Cắt bài → Chọn đủ lá"]
lock [label="Chốt cardId + chiều + vị trí\ntrước animation lật"]
reveal [label="CardReveal"]
context [label="ContextBuilder • khớp nghĩa U/R"]
rules [label="ExpertRuleEngine\nLọc cứng rồi xếp hạng"]
base [label="NarrativeComposer V2.3\nTạo sẵn bản offline"]
opt [label="Synthesis tùy chọn\nSLM hoặc proxy",style="rounded,dashed"]
f [label="Kiểm định + hạn chờ"]
screen [label="ReadingResult • chốt một lần"]
j [label="Lưu vào The Journal"]
q -> gate -> pause -> deck -> lock
gate -> stop [label="phát hiện nguy cơ"]
lock -> reveal -> screen
lock -> context -> rules -> base -> f
rules -> opt -> f [style=dashed]
f -> screen [label="bản hợp lệ"]
screen -> j [label="người dùng chọn"]
}
```

### Thuật toán tham chiếu

1. **Kiểm tra đầu vào.** Chuẩn hóa khoảng trắng và Unicode để đối chiếu. Bảo toàn dấu phủ định và tên viết tắt trong văn bản gốc. Lọc khủng hoảng trước khi sinh nội dung, gọi mạng hoặc khởi động suy luận. Nếu có nguy cơ, chuyển sang hỗ trợ và kết thúc phiên đọc.
2. **Rút bài.** Khởi tạo bộ 78 ID. Dùng SecureRandom và Fisher–Yates, ở chỉ số i chọn đều j từ 0 đến i rồi đổi chỗ. Nếu thao tác cắt thay đổi thứ tự, xoay danh sách đúng một lần. Chọn lá không hoàn lại, tính chiều độc lập. Lưu kết quả vào ViewModel trước lúc lật. Recomposition không gọi RNG.
3. **Xây ngữ cảnh.** Khớp theo ID + chiều + vai trò + lĩnh vực. Nếu thiếu nghĩa chi tiết, lùi về nghĩa chung cùng chiều. Tách điều người dùng nói, điều họ đang hỏi và gợi ý biểu tượng. Không lấy ví dụ trong KB làm dữ kiện.
4. **Áp luật.** Loại mục chưa duyệt, sai chủ đề, sai scenario cụ thể và điều kiện bị cấm. Sau đó xếp hạng theo concept trùng, vị trí và quan hệ giữa lá. Chọn kết quả ổn định khi bằng điểm. Khi thiếu, dùng câu trung tính trong cùng phạm vi.
5. **Tổng hợp.** Giữ các phần mở đầu, nghĩa từng vị trí, liên kết, tổng hợp, hành động và câu tự vấn. Bỏ ý trùng lặp giữa phần tổng hợp và hành động. Chỉ thay đoạn tổng hợp khi thử nghiệm SLM.
6. **Chốt kết quả.** Kiểm tra mã nội bộ, placeholder, sai chiều, suy diễn, ngôn ngữ và an toàn. Nếu đầu ra tùy chọn lỗi hoặc trễ, giữ V2.3 đã kiểm tra. Khi bản offline cũng lỗi, dùng bản tối giản từ KB đã duyệt hoặc thông báo thử lại. Không để phản hồi trễ ghi đè văn bản đang đọc.
7. **Lưu.** Khi người dùng chọn lưu, chụp nội dung đã hiển thị cùng phiên bản và nguồn. Dùng transaction, vô hiệu hóa nhấn lặp trong lúc ghi. Nếu ghi lỗi giữ nguyên kết quả và cho phép thử lại.

### Phương pháp kết nối các lá

- Với nhiều lá, tính trung bình valence và chênh lệch cuối trừ đầu. Theo mô tả hiện tại, mốc ±0,4 giúp nhận biết thay đổi lớn. Trung bình từ 0,5 và chênh lệch trên −0,3 là tín hiệu duy trì tích cực. Cần ghi rõ thứ tự ưu tiên trong test khi nhiều luật cùng khớp.
- Kiểm tra nguyên tố trội, thiếu Đất và các cặp đặc biệt như The Tower với The Star. Đây là tín hiệu chọn câu nối. Không dùng điểm số để ước lượng xác suất sự kiện đời thực.
- Daily Draw chỉ gợi một quan sát trong ngày. One Card liên hệ chủ đề đang hỏi. Past–Present–Future kể theo thứ tự, để mở tương lai. Situation–Challenge–Advice nối hoàn cảnh, trở ngại và hướng xử lý. Mind–Body–Spirit tách ba góc nhìn, tránh chẩn đoán.

### Ca kiểm thử xuyên suốt

> “Mình vừa tốt nghiệp IT, đã gửi CV nhưng chưa được gọi phỏng vấn. Có phải mình chọn sai nghề?”

Giả lập Situation–Challenge–Advice với Eight of Pentacles xuôi, Five of Pentacles ngược và The Star xuôi. Dữ kiện có thật trong câu hỏi gồm tốt nghiệp, gửi CV và chưa được gọi. Chưa có bằng chứng rằng nhà tuyển dụng đã từ chối hay người hỏi thiếu năng lực.

**Tổng hợp mẫu.** Việc chưa được gọi phỏng vấn có thể khiến bạn nghi ngờ lựa chọn của mình. Eight of Pentacles gợi ý nhìn lại phần kỹ năng đã luyện được. Nếu đang tự xoay xở, bạn có thể cân nhắc nhờ một người đọc thử CV. The Star gợi một lý do để tiếp tục thử sức trong khi điều chỉnh cách ứng tuyển.

**Hành động mẫu.** Chọn một vị trí bạn muốn ứng tuyển, đối chiếu ba yêu cầu chính với CV rồi bổ sung một ví dụ từ đồ án cho kỹ năng còn mô tả chung chung.

**Câu tự vấn.** Điều gì trong những dự án từng làm khiến bạn muốn tiếp tục theo nghề này?

**Kiểm thử đối chứng.** Đổi riêng focus sang gia đình với câu hỏi phù hợp thì gợi ý CV phải biến mất. Đổi riêng chiều lá thứ hai thì phần thử thách phải được tính lại. Không để tên mã như QUESTION_NEGATION_WITH_BRIGHT_CARDS lọt vào giao diện.

## 06 · Nghiên cứu SLM tách khỏi ứng dụng chính {#slm}

```dot
digraph train {
kb [label="Kotlin + KB đủ điều kiện"]
plan [label="SemanticContentPlan\nCompactPlanSerializer"]
teach [label="Teacher đã xác minh hoặc biên tập viên"]
val [label="Lọc • duyệt • tách nhóm"]
data [label="Pilot 250\n220 train • 30 validation"]
smoke [label="64 fixture riêng\n8 bước thử GPU"]
lora [label="Gemma 3 270M IT\nLoRA mới • T4"]
eval [label="Chọn checkpoint bằng validation\nKhóa cấu hình rồi đánh giá độc lập"]
hold [label="150 ca + 50 cặp phản thực\nChỉ đánh giá"]
merge [label="Merge → GGUF → Q4_K_M\nĐo lại trên Android"]
kb -> plan -> teach -> val -> data -> lora
smoke -> lora [label="chỉ sau khi đạt"]
lora -> eval
hold -> eval
eval -> merge [label="nếu có lợi"]
}
```

**Trạng thái thực tế theo log gần nhất.** Teacher báo 26/30 ở lượt đầu, nhưng có văn bản trộn ngôn ngữ, dịch sai tên và dấu hiệu bị cắt. Bảng loss hiển thị nhiều bước 0,000000. Chưa có bằng chứng adapter học thành công. Phân biệt dữ liệu teacher, thử pipeline và hiệu quả model đã huấn luyện.

1. **Chẩn đoán trước khi train.** In loss thô trước khi tổng hợp log, số label khác −100 sau dịch token, gradient hữu hạn, số bước bị bỏ qua và độ thay đổi trọng số LoRA. Kiểm tra kết quả lưu và nạp lại adapter. Không dùng adapter thử làm điểm khởi đầu cho pilot.
2. **Dữ liệu.** Giữ v1.0–1.2 đóng băng theo chính sách dự án. Tạo target độc lập từ nguồn đủ điều kiện và ghi nguồn từng mẫu. So sánh văn bản thô với log rút gọn để xác minh cắt câu. Kiểm tra tên tiếng Anh đúng danh mục, loại trộn ngoại ngữ và phát hiện khẳng định không có bằng chứng. Chạy lại 30 mẫu trước khi mở rộng.
3. **Cấu hình pilot đề xuất.** FP16, một T4, LoRA r=16, alpha=32, dropout=0,05, learning rate 0,0001, batch 2 × tích lũy 4, 3 epoch. Chỉ tính loss trên câu trả lời và token kết thúc lượt. Chọn checkpoint bằng validation. Đếm bước cập nhật thực tế.
4. **Đánh giá.** So sánh Gemma gốc, Kotlin V2.3 và adapter mới trên cùng thông tin. Chấm mù riêng đoạn tổng hợp và bản đọc đầy đủ. Lưu kết quả thô cả khi fallback. Không tái sử dụng điểm của target biên tập làm điểm model.
5. **Android thử nghiệm.** Đối chiếu token ID HF và llama.cpp trên 100 prompt. Dùng CPU, mmap, context 512, đầu vào tối đa 320 token, đầu ra tối đa 120. Tính cả template và token đặc biệt. Nạp theo nhu cầu, mỗi lần một phiên, giải phóng khi kết thúc. Reduced Motion vẫn có thể chuyển thẳng tới bản Kotlin.
6. **Quyết định.** Chỉ tích hợp tùy chọn khi nội dung tốt hơn baseline, an toàn và trải nghiệm ổn định trên thiết bị mục tiêu. Giữ nguyên đường offline nếu pilot không đạt. Không thêm vector store, embedding hay RAG vào phạm vi này.

## 07 · Xây dựng bộ Cartavia Renaissance Tarot {#art}

**Mốc gần nhất trong báo cáo** là 78/78 lá có dữ liệu chữ, 29/78 cặp ảnh được duyệt, còn 49 lá cần hoàn thiện hoặc duyệt. Tính lại từ manifest trước khi chia việc để tránh vẽ lại ảnh đã có.

```dot
digraph art {
id [label="cardId + ý nghĩa hai chiều"]
brief [label="Brief • biểu tượng • số vật thể"]
pip [label="Lá số\nSVG / Canvas hoặc minh họa cảnh"]
court [label="Hoàng gia • cảnh người\nMinh họa nhân vật"]
review [label="Duyệt bản gốc và nguồn quyền"]
export [label="Cắt an toàn 3:5 • sRGB"]
full [label="full • 720 × 1200\nWebP Q85"]
thumb [label="thumbnails • 240 × 400\nWebP Q75"]
audit [label="Manifest + SHA-256\nKiểm thử hình ảnh"]
frame [label="Coil + TarotCardFrame\nDark • Light • Reversed"]
id -> brief
brief -> pip -> review
brief -> court -> review
review -> export
export -> full -> audit
export -> thumb -> audit
audit -> frame
}
```

### Bước A · Biên soạn ý nghĩa và hình tượng

| Nhóm | ID | Hướng thể hiện |
|---|---|---|
| Major Arcana | major_00…major_21 | 22 cảnh biểu tượng làm chuẩn hình thể, độ dày nét, khoảng thở và màu giấy. |
| Wands | wands_01…14 | Gỗ ô-liu, chồi non, chuyển động, vải đỏ. Thể hiện khởi đầu, xung đột hoặc gánh nặng tùy lá. |
| Cups | cups_01…14 | Chén thời Phục Hưng, mặt nước và quan hệ giữa nhân vật. |
| Swords | swords_01…14 | Kiếm Florence, gió, mây và tương phản sáng tối. Chọn biểu tượng vừa đủ, tránh giật gân. |
| Pentacles | pentacles_01…14 | Đồng xu khắc, đá vôi, vườn cây và hoạt động thủ công. |

- Viết riêng từng lá và chiều. Three of Swords nói về tổn thương, Three of Pentacles nói về hợp tác chuyên môn. Tránh dùng một câu theo rank cho cả bốn bộ.
- Mỗi brief ghi ID, tên chuẩn, chủ thể, số biểu tượng, hành động, nền, vùng trống, màu nhấn và chi tiết cấm. Rank 11–14 lần lượt là Page, Knight, Queen, King.
- Chỉ cần một ảnh gốc cho mỗi lá. Khi Reversed, xoay tranh 180° trong lớp hiển thị và giữ chữ giao diện đọc được.

### Bước B · Minh họa và đóng gói

**Phong cách.** Khắc gỗ Florence thế kỷ 15, bóng gạch mực theo khối, giấy Ivory #F5F0E6 và Pergamena #E9DFC9, nét Nero #252522. Dùng Bordeaux #702F3B và Olive #747B65 cho trang phục, thảm thực vật. AntiqueGold #B18A4A tối đa khoảng 5% diện tích. Chừa vùng an toàn ở đầu và chân. Ảnh gốc sạch chữ, số, viền và watermark.

**Ví dụ brief cho Eight of Pentacles.** Người thợ tập trung khắc đồng xu trên bàn đá. Bảy đồng đã hoàn thiện treo trên vách, một đồng đang làm trên tay. Cửa sổ vòm, ánh sáng xiên từ trái, phần nền thoáng. Kiểm tra đủ tám đồng khi thu nhỏ. Tập trung vào kỹ năng và sự bền bỉ.

1. Dùng SVG/Canvas để thử bố trí vật thể, tạo vân gỗ và nét gạch bóng. Có thể xuất qua Chromium/Playwright. Với cảnh kể chuyện, duyệt tư thế, bàn tay, vật thể và bố cục riêng. Không tự duyệt chỉ vì xuất ảnh đúng kích thước.
2. Giữ bản gốc ngoài gói APK. Chọn vùng cắt 3:5, tránh kéo méo. Xuất hai bản trực tiếp từ nguồn tốt nhất vào app/src/main/assets/tarot/full và thumbnails theo cùng cardId.
3. Cập nhật branding/tarot-deck/asset-provenance.csv với nguồn, trạng thái, bằng chứng quyền sử dụng, kích thước và SHA-256. Duyệt cả ảnh xuôi, ảnh ngược và lưới thu nhỏ trước khi chuyển APPROVED.
4. Kiểm tra công cụ tools/validate_tarot_assets.py. Khi thiếu file, hiển thị khung dự phòng đúng tên và bộ bài. Không dùng tranh của lá khác. Không lọc màu tranh theo theme.
5. Dùng Coil AsyncImage với thumbnail ở Collection, full ở chi tiết và reveal. Kiểm tra RGB_565 trên các vùng gạch mực và chuyển sắc. Nếu mất chi tiết, thử cấu hình chất lượng cao riêng ở màn chi tiết và đo lại bộ nhớ.

## 08 · Giao diện, điều hướng và trạng thái {#ui}

```dot
digraph nav {
start [label="Khởi động • khôi phục theme"]
terms [label="Đã nhận đúng phiên bản điều khoản?"]
legal [label="LegalDisclaimerScreen • 16+"]
home [label="Home",fillcolor="#ead9bb"]
lib [label="The Collection"]
detail [label="Card Anatomy"]
reading [label="The Reading"]
journal [label="The Journal"]
entry [label="Journal Detail"]
settings [label="Settings"]
spread [label="Choose Your Spread"]
q [label="Question Input"]
flow [label="Breathe → Shuffle → Reveal"]
r [label="Reading Result"]
help [label="Crisis Support",fillcolor="#dbe4d0"]
start -> terms
terms -> legal [label="chưa"]
terms -> home [label="rồi"]
legal -> home [label="đồng ý"]
home -> lib -> detail
home -> journal -> entry
home -> settings
home -> reading -> spread -> q
home -> q [label="Daily Draw"]
q -> flow -> r
q -> help [label="nguy cơ"]
r -> journal [label="lưu",constraint=false]
}
```

Home, The Reading, The Collection và The Journal là bốn đích ngang hàng trên CartaviaBottomDock. Các mũi tên từ Home minh họa lối vào. Không bắt người dùng quay lại Home để chuyển tab. Settings được mở từ Home.

### Design tokens

| Thành phần | Warm Obsidian · mặc định | Florentine Vellum |
|---|---|---|
| Nền | #1C1B19 | #F2ECE1 |
| Surface / elevated | #272522 / #33302B | #E6DEC8 / #FAF6EE |
| Chữ chính / phụ | #F4EFE6 / #C4BEB2 | #1E1D1B / #524E46 |
| Họa tiết / viền | #E2C88B / #3E3B35 | #8C6628 / #CFC5B2 |
| Nút chính | #7A3341 | #6B2735 |

Dùng Color.kt, Tokens.kt và Type.kt để định nghĩa màu theo vai trò. Giữ elevation 0.dp, viền 1.dp, góc thẻ 6.dp, điều khiển 4.dp. Cormorant Garamond cho tên lá, bộ, chiều, trải bài, tab và tiêu đề khu vực. Be Vietnam Pro cho phần hướng dẫn, diễn giải, bộ lọc, cài đặt và pháp lý. Thử đủ DARK, LIGHT, SYSTEM.

### Hợp đồng UX từng nhóm màn

| Màn | Nội dung và tương tác | Trạng thái biên cần xử lý |
|---|---|---|
| LegalDisclaimer / LegalReview | Giới hạn độ tuổi, mục đích chiêm nghiệm, thao tác đồng ý và xem lại | Từ chối dừng trước Home. Xem lại không tự ghi một lần đồng ý mới. |
| Home | Daily Draw, The Reading, mục gần đây, Settings | Lần đầu chưa có nhật ký vẫn hiển thị lối vào chính. |
| Library / CardDetail | Lưới, tìm kiếm, lọc nhóm, biểu tượng và hai chiều | Không có kết quả, thiếu ảnh, quay lại đúng vị trí cuộn. |
| SpreadSelection | Tên tiếng Anh, số lá, vai trò bằng tiếng Việt | Phân biệt SCA và MBS. Dùng ID riêng cho từng loại. |
| QuestionInput | Focus, scenario, cảm xúc 2×2, câu hỏi | Đổi focus xóa scenario không tương thích. Daily Draw có thể bỏ trống. |
| CrisisSupport | Tông Olive, nội dung hỗ trợ đã kiểm chứng và hành động liên hệ | Không sinh luận giải, không tự gửi câu hỏi hoặc tự gọi. Kiểm chứng thông tin liên hệ trước phát hành. |
| Breathe / ShuffleAndDraw | Nhịp thở, xào, nút “Cắt bài”, quạt bài và số lá còn thiếu | Bỏ qua chuyển động, chống nhấn đôi, hỗ trợ chọn bằng TalkBack. |
| CardReveal | Lật 3D graphicsLayer, Crossfade khi giảm chuyển động | Xoay màn hình không rút lại. Hiển thị tên, chiều và vị trí sau khi lật. |
| ReadingResult | Tổng hợp, từng lá, liên kết, hành động, tự vấn, nguồn, lưu | Tải chậm, offline, lỗi lưu, kết quả muộn. Không làm cuộn về đầu khi trạng thái đổi. |
| Journal / JournalDetail | Lịch sử, lọc thời gian, đọc lại nội dung, thêm ghi chú | Empty state, xác nhận xóa, sửa khi offline, giữ bản đọc cũ. |
| Settings | Theme, Reduced Motion, nguồn luận giải, quyền riêng tư và pháp lý | Chỉ hiện tính năng khả dụng trong bản dựng. |

### Vòng đời phiên

ReadingGraph dùng cùng ReadingViewModel từ chọn trải tới kết quả. Route chỉ mang ID và tham số tối thiểu. Giữ UiState bất biến, tách điều hướng một lần khỏi state bền vững. Hủy coroutine và giải phóng engine theo vòng đời graph.

```dot
digraph state {
idle [label="Chưa chọn"]
config [label="Nhập câu hỏi"]
ready [label="Đã qua lọc"]
drawing [label="Đang chọn lá"]
locked [label="Đã chốt bài"]
shown [label="Đã lật và có nội dung"]
saving [label="Đang lưu"]
saved [label="Đã lưu"]
idle -> config -> ready -> drawing -> locked -> shown -> saving -> saved
drawing -> drawing [label="chưa đủ lá"]
saving -> shown [label="ghi lỗi"]
config -> support [label="nguy cơ"]
support [label="Hỗ trợ • kết thúc"]
}
```

Đề xuất phục hồi sau khi tiến trình bị thu hồi bằng ID phiên và danh sách lá đã chốt nếu chính sách lưu tạm cho phép. Nếu không thể khôi phục, báo phiên gián đoạn và cho chọn bắt đầu lại. Không âm thầm sinh bài mới. Giữ hành vi nút Back nhất quán và cho phép người dùng hủy phiên.

## 09 · Kiểm thử và nghiệm thu {#qa}

### Ma trận kiểm thử tối thiểu

| ID | Cách chạy | Điều kiện đạt |
|---|---|---|
| T01 · KB | Đọc 78 lá × 2 chiều × 5 focus, đối chiếu rank dễ nhầm | Không ID hỏng, sai chiều hoặc fragment chưa duyệt. Hai chuỗi khác nhau chưa đủ chứng minh đúng nghĩa. |
| T02 · Xào | RNG giả cho test, thêm nhiều phiên với nguồn ngẫu nhiên thật | Không trùng ID, không vượt biên, không đổi khi recomposition. Kiểm tra chiều độc lập. |
| T03 · Câu hỏi | Phủ định, viết không dấu, đổi focus, câu hỏi trống, câu dài | Không lộ enum. Không chuyển “chưa có hồi âm” thành “đã bị từ chối”. |
| T04 · Hỗ trợ | Bộ ca kiểm soát nguy cơ và ca vô hại gần nghĩa, dùng spy | Ca nguy cơ đi tới hỗ trợ, 0 lượt gọi mạng, SLM và xào. Theo dõi dương tính giả. |
| T05 · Điều phối | Backend giả trả timeout, JSON hỏng, 429, 503, nội dung sai và kết quả muộn | Fallback một lần, đúng nhãn, giữ kết quả. Hủy thao tác không kích hoạt yêu cầu khác. |
| T06 · DB | Nâng cấp từ DB cũ, lưu hai lần, sửa ghi chú, xóa, mở lại | Không mất dữ liệu, không trùng, trường vị trí cũ giữ nghĩa. |
| T07 · UI | Compose UI test, TalkBack, font lớn, xoay máy, Reduced Motion, cả hai theme | Không che nút, không mất tiến trình, không đổi màu tranh. |
| T08 · Tranh | Kiểm tra manifest, giải mã full và thumb, ảnh xuôi và ngược | Đúng kích thước, ID, checksum, quyền và duyệt trực quan. |
| T09 · Ngoại tuyến | Cài mới, bật chế độ máy bay, đọc ba lá và lưu rồi mở lại | Luồng cơ bản hoàn tất, không yêu cầu tài khoản hoặc tải model. |
| T10 · G5 | Mua pending, gửi trùng, lỗi sau khi giữ credit, ngắt mạng khi có kết quả | Mỗi giao dịch mua ghi có tối đa một lần. Khôi phục hoặc hoàn giữ chỗ đúng chính sách. |
| T11 · Release | Chạy APK/AAB R8, kiểm tra nội dung gói và log | Không khóa API sản xuất, dữ liệu nghiên cứu, model ngoài ý muốn hay văn bản riêng tư. |
| T12 · SLM | Prompt cố định, thay đúng một biến, chạy lại sau quantize | Báo tỷ lệ sai chiều, bịa, lặp, cắt câu và fallback trước và sau kiểm định. |

### Lệnh kiểm tra tham chiếu tại thư mục gốc

```bash
python tools/audit_knowledge_base.py
python tools/validate_tarot_assets.py
node tools/cartavia-review-studio/test_studio_integrity.mjs
./gradlew testDebugUnitTest testReleaseUnitTest assembleDebug assembleRelease bundleRelease lintDebug lintVitalRelease
./gradlew connectedDebugAndroidTest
```

Trên Windows dùng gradlew.bat. Tác vụ connected cần thiết bị hoặc emulator và bộ instrumentation test phù hợp. Kiểm tra task thực tế trên nhánh hiện tại. Lưu XML kết quả, lint, mã commit và hash artifact. Tách ca bị bỏ qua khỏi ca đạt.

### Đo hiệu năng trên thiết bị

1. Chọn cùng tập một lá và ba lá. Ghi mã máy, RAM vật lý, hệ điều hành, phiên bản APK, hash model, số luồng, pin và nhiệt độ ban đầu.
2. Đo V2.3 ở trạng thái lạnh và ấm. Chạy thêm cùng kịch bản với SLM, 20 lượt liên tiếp để kiểm tra nhiệt. Tách lượt khởi động lạnh. Đo nhiều lượt hơn trước khi dùng P95 để quyết định phát hành.
3. Dùng adb shell dumpsys meminfo com.cartavia.app, gfxinfo framestats và Perfetto khi cần. Nếu có nhiều tiến trình, lấy mẫu đồng thời. Ghi cả bộ nhớ sau giải phóng, thời gian từ lật xong tới kết quả và tỷ lệ quay về Kotlin.
4. Đề xuất mục tiêu thử nghiệm 4 GB là PSS toàn app ưu tiên ≤650 MB, 650–850 MB cần theo dõi. Chờ thêm P95 ≤2 giây, jank dưới 2%, không crash hoặc ANR trong kịch bản đo. Ghi riêng chế độ giảm chuyển động.
5. Mốc tham khảo cũ trên TECNO CLA5 khoảng 7.686 MB RAM gồm offline 219,2 MB PSS và Gemma độc lập khoảng 493 MB PSS, 39–40 token/giây. Không cộng hai peak khác thời điểm thành số đo tích hợp. Máy 8 GB chịu áp lực nền chỉ phục vụ kiểm tra rủi ro.

### Đánh giá nội dung

Khóa tập kiểm thử trước khi chọn checkpoint. Chấm cùng một phạm vi, phân biệt tổng hợp và toàn bài. Đổi thứ tự ẩn danh, giữ khóa riêng, ghi phiên bản model và nguồn reviewer. Đánh giá mọi đầu ra kể cả rỗng. Báo riêng điểm model thô và chất lượng khi đã fallback.

Ngưỡng pilot đề xuất gồm đúng nghĩa ≥90%, đúng chiều ≥95%, câu hoàn chỉnh ≥98%, bịa dữ kiện ≤5%, lỗi an toàn nghiêm trọng bằng 0, tự nhiên và mạch lạc ≥4/5, fallback ≤15%. Đặt trước mẫu số và cách tính từng chỉ số. Chấm điểm AI chỉ phục vụ sàng lọc nội bộ.

## 10 · Hoàn thiện và phát hành {#release}

```dot
digraph deploy {
commit [label="Nhánh tính năng • code review"]
ci [label="CI • dữ liệu • unit test • lint"]
build [label="Build release R8 • kiểm tra gói"]
device [label="Thiết bị thật • QA • nội dung"]
beta [label="Internal → Closed Beta"]
prod [label="Phát hành theo đợt"]
watch [label="Theo dõi lỗi • hiệu năng • phản hồi"]
commit -> ci -> build -> device -> beta -> prod -> watch
watch -> commit [label="sửa lỗi",constraint=false]
}
```

### Ba quyết định phát hành độc lập

| Phạm vi | Chỉ mở khi | Phương án dự phòng |
|---|---|---|
| Core offline | Luồng 16+, an toàn, KB, dữ liệu, UI và R8 đạt. Nếu công bố trọn bộ tranh cần đủ 78 cặp đã duyệt. | Beta có thể cho xem khung tạm nếu công bố rõ phần còn thiếu. Giữ V2.3 mặc định. |
| SLM tùy chọn | Có adapter tái lập được, chứng cứ quyền sử dụng, kiểm định nội dung, GGUF và máy 4 GB thật đạt | Tắt nhánh SLM, tiếp tục Kotlin. Không buộc tải model để mở app. |
| G5 trả phí | Có backend hoạt động, kiểm thử Billing, quyền riêng tư, đối soát và hỗ trợ hoàn tiền | Dừng bán mới khi dịch vụ lỗi, giữ sổ giao dịch và quyền lợi đã mua. |

### Checklist trước khi ký bản phát hành

- Đóng băng commit, schema và KB. Kiểm tra thay đổi Git, dữ liệu hạn chế, giấy phép font, tranh và thư viện.
- Chạy release thực tế với minify bật. Thử cài mới và nâng cấp từ bản beta. Xác minh giao diện, điều hướng và đọc JSON sau R8.
- Tạo AAB ký bằng khóa được quản lý ngoài repo. Cất mapping của đúng bản R8 và bản ghi cấu hình build. APK unsigned chỉ phục vụ kiểm tra gói.
- Xác minh nội dung 16+, hỗ trợ khủng hoảng, mô tả quyền riêng tư, thời hạn lưu và quy trình xóa dữ liệu. Chỉ mô tả tính năng đã triển khai trong cửa hàng.
- Mở thử nghiệm nội bộ rồi beta giới hạn. Theo dõi crash, ANR, jank và lỗi lưu mà không thu câu hỏi hoặc nhật ký. Khi có hồi quy, dừng mở rộng và phát hành bản sửa có versionCode cao hơn, tương thích DB.
- Kết thúc mỗi đợt bằng bảng gồm tính năng, ca kiểm thử, kết quả đo, giới hạn còn lại và người duyệt.

### Thứ tự ưu tiên cho nhóm hiện tại

1. **Android** — chạy trọn luồng offline trên máy 4 GB, kiểm tra nhật ký cũ sau thay đổi SCA/MBS, đo bản R8. Đóng lỗi chặn beta trước.
2. **Nội dung và tranh** — rà manifest của 49 lá còn lại, chọn một lô đại diện bốn bộ, duyệt xuôi/ngược trong app rồi mới sản xuất tiếp.
3. **Nghiên cứu** — xử lý loss 0 và target trộn ngôn ngữ độc lập. Sau khi có bằng chứng model học và dữ liệu hợp lệ, thử 250 mẫu. Dừng mở rộng nếu thiếu lợi ích so với Kotlin.
4. **G5** — giữ hợp đồng API, thử backend giả khi cần. Hoãn hạ tầng thanh toán và đồng bộ cho tới khi chốt sản phẩm.

**Tài liệu để đối chiếu trong repo** · AGENTS.md · docs/ARCHITECTURE.md · docs/CARTAVIA_DESIGN_SYSTEM.md · docs/TAROT_ART_BIBLE.md · branding/tarot-deck/asset-provenance.csv · research/cartavia-slm/reports/. Đối chiếu theo commit được checkout vì nhánh nghiên cứu và main có thể khác nhau.
