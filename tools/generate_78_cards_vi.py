#!/usr/bin/env python3
"""
Generates the complete 78-card Vietnamese tarot dataset (schema 1.1.0)
and pre-populates branding/tarot-deck/asset-provenance.csv with all 78 rows.
Enforces cartavia-safety-ethics: 25-40 word suggested_action, zero forbidden commands/predictions.
"""

from __future__ import annotations

import csv
import json
from pathlib import Path

FORBIDDEN_PHRASES = (
    "bạn phải",
    "bắt buộc",
    "đừng bao giờ",
    "chắc chắn sẽ",
    "vận hạn đã định",
    "vũ trụ đã an bài",
)

PROTOTYPE_IDS = {"major_00", "major_01", "major_02", "major_17"}

MAJOR_ARCANA = [
    (0, "0", "The Fool", "Kẻ Khờ", "AIR", 0.8, -0.4,
     ["Khởi đầu mới", "Tự do", "Tin tưởng", "Trải nghiệm"],
     ["Do dự", "Thiếu chuẩn bị", "Bốc đồng"],
     "Nhân vật trẻ tuổi đứng bên rìa vách đá với hành trang gọn nhẹ, ánh mắt hướng lên bầu trời và đóa hoa hồng trắng trên tay biểu trưng cho sự thuần khiết trong ý định.",
     "một khởi đầu rộng mở với sự tò mò trong trẻo và tinh thần sẵn sàng trải nghiệm",
     "sự chênh vênh giữa nỗi sợ bước ra vùng an toàn và sự vội vã thiếu quan sát thực tế"),
    (1, "I", "The Magician", "Nhà Ảo Thuật", "AIR", 0.9, -0.5,
     ["Chủ động", "Năng lực", "Tập trung", "Hiện thực hóa"],
     ["Phân tán", "Hoài nghi", "Lãng phí tiềm năng"],
     "Nhà Ảo Thuật đứng bên bàn đá hội tụ đủ bốn biểu tượng nguyên tố, một tay hướng lên trời và một tay chỉ xuống đất như cầu nối giữa ý tưởng và hành động.",
     "quyền tự quyết và khả năng biến suy nghĩ thành hành động cụ thể bằng nguồn lực sẵn có",
     "năng lượng bị phân tán hoặc sự tự nghi ngờ khiến các công cụ sẵn có chưa phát huy hết"),
    (2, "II", "The High Priestess", "Nữ Tu Tối Cao", "WATER", 0.4, -0.3,
     ["Trực giác", "Tĩnh lặng", "Nội tâm", "Quan sát"],
     ["Bỏ qua trực giác", "Ồn ào bên ngoài", "Bất an"],
     "Nữ Tu ngồi điềm tĩnh giữa hai cột trụ sáng tối, tay giữ cuộn giấy kín trước tấm màn che tri thức thầm lặng.",
     "khoảng lặng cần thiết để lắng nghe trực giác và quan sát tinh tế trước khi vội kết luận",
     "sự xao nhãng bởi tiếng ồn bên ngoài khiến bạn tạm mất kết nối với cảm nhận bên trong"),
    (3, "III", "The Empress", "Nữ Hoàng", "EARTH", 0.9, -0.3,
     ["Nuôi dưỡng", "Sáng tạo", "Dịu dàng", "Trù phú"],
     ["Kiệt sức", "Quên chăm sóc mình", "Trì trệ"],
     "Nữ Hoàng ngồi giữa khu vườn xanh mát với vương miện mười hai ngôi sao, biểu trưng cho sự sinh sôi, chăm sóc và vẻ đẹp hài hòa.",
     "nhịp sống ấm áp, khả năng nuôi dưỡng bản thân, mối quan hệ và các dự án sáng tạo",
     "cảm giác cạn kiệt khi bạn chăm lo cho xung quanh quá nhiều mà quên giữ lại sự dịu dàng cho mình"),
    (4, "IV", "The Emperor", "Hoàng Đế", "FIRE", 0.7, -0.4,
     ["Cấu trúc", "Kỷ luật", "Vững vàng", "Trách nhiệm"],
     ["Cứng nhắc", "Kiểm soát quá mức", "Áp lực"],
     "Hoàng Đế ngồi trên ngai đá vững chãi, tay cầm quyền trượng tượng trưng cho trật tự, ranh giới rõ ràng và sự bảo hộ đáng tin cậy.",
     "nền tảng kỷ luật, tư duy hệ thống và khả năng thiết lập ranh giới lành mạnh",
     "sự cứng nhắc hoặc nhu cầu kiểm soát mọi chi tiết đang tạo ra căng thẳng không cần thiết"),
    (5, "V", "The Hierophant", "Giáo Hoàng", "EARTH", 0.5, -0.2,
     ["Truyền thống", "Học hỏi", "Giá trị cốt lõi", "Định hướng"],
     ["Khuôn sáo", "Gò bó", "Tự tìm lối riêng"],
     "Vị Giáo Hoàng truyền đạt tri thức giữa hai cột trụ cổ điển, gợi nhắc về sự kế thừa kinh nghiệm và những giá trị bền vững.",
     "sự tìm về những nguyên tắc nền tảng, tinh thần học hỏi từ người đi trước hoặc cộng đồng tin cậy",
     "cảm giác bị gò bó bởi kỳ vọng truyền thống, thôi thúc bạn rà soát lại điều gì thực sự phù hợp với mình"),
    (6, "VI", "The Lovers", "Đôi Lứa", "AIR", 0.8, -0.4,
     ["Hòa hợp", "Lựa chọn chân thành", "Kết nối", "Đồng điệu"],
     ["Mâu thuẫn giá trị", "Lưỡng lự", "Lệch nhịp"],
     "Hai nhân vật đứng dưới ánh mặt trời ấm áp, biểu trưng cho sự gặp gỡ của hai tâm hồn và lựa chọn xuất phát từ giá trị chân thật.",
     "sự đồng điệu sâu sắc và những quyết định được đưa ra từ sự trung thực với trái tim",
     "sự phân vân giữa hai hướng đi hoặc cảm giác lệch nhịp trong giao tiếp và giá trị chung"),
    (7, "VII", "The Chariot", "Cỗ Xe", "WATER", 0.8, -0.4,
     ["Ý chí", "Tiến bước", "Kiểm soát hướng đi", "Quyết tâm"],
     ["Mất lái", "Nóng vội", "Phân cực"],
     "Người đánh xe giữ vững dây cương điều phối hai nhân sư đen trắng, tượng trưng cho nghệ thuật cân bằng các lực đối lập để tiến về phía trước.",
     "đà tiến triển mạnh mẽ nhờ sự tập trung ý chí và khả năng điều hòa những cảm xúc trái chiều",
     "cảm giác mất phương hướng tạm thời khi bạn cố gắng đẩy nhanh tiến độ mà thiếu điểm tựa"),
    (8, "VIII", "Strength", "Sức Mạnh", "FIRE", 0.8, -0.3,
     ["Kiên nhẫn", "Dịu dàng", "Nội lực", "Bao dung"],
     ["Tự ti", "Nóng nảy", "Mệt mỏi nội tâm"],
     "Nhân vật nhẹ nhàng vuốt ve sư tử bằng sự điềm tĩnh, khẳng định sức mạnh bền bỉ nhất đến từ lòng trắc ẩn và sự tự chủ.",
     "nội lực êm dịu giúp bạn đối diện với cảm xúc mạnh hoặc thử thách khó khăn bằng sự bao dung",
     "trạng thái dễ tự trách mình hoặc phản ứng vội vàng khi nguồn năng lượng bình tĩnh đang xuống thấp"),
    (9, "IX", "The Hermit", "Ẩn Sĩ", "EARTH", 0.4, -0.3,
     ["Chiêm nghiệm", "Tĩnh tại", "Tự vấn", "Ánh sáng nội tâm"],
     ["Cô lập", "Thu mình quá mức", "Né tránh"],
     "Ẩn Sĩ đứng trên đỉnh núi tĩnh lặng, tay nâng chiếc đèn lồng chứa ngôi sao sáu cánh soi sáng từng bước chân phía trước.",
     "khoảng thời gian quý giá để ở một mình, chắt lọc trải nghiệm và tìm thấy câu trả lời từ bên trong",
     "ranh giới mong manh giữa sự tĩnh lặng lành mạnh và cảm giác thu mình né tránh kết nối"),
    (10, "X", "Wheel of Fortune", "Bánh Xe Vận Mệnh", "FIRE", 0.6, -0.4,
     ["Chu kỳ", "Chuyển biến", "Thích nghi", "Nhịp điệu mới"],
     ["Kháng cự thay đổi", "Bất ổn", "Lặp lại vòng cũ"],
     "Bánh xe chuyển động không ngừng giữa bốn góc biểu tượng, nhắc rằng mọi giai đoạn đều mang tính chu kỳ và luôn vận động.",
     "sự chuyển giao tự nhiên của hoàn cảnh, mở ra góc nhìn linh hoạt trước những điều không cố định",
     "cảm giác hụt hẫng khi mọi thứ đổi chiều ngoài dự tính hoặc tâm lý bám víu vào trạng thái cũ"),
    (11, "XI", "Justice", "Công Lý", "AIR", 0.6, -0.4,
     ["Công bằng", "Minh bạch", "Cân bằng", "Trách nhiệm"],
     ["Thiên vị", "Thiếu rõ ràng", "Tự phán xét"],
     "Nhân vật cầm cán cân và thanh kiếm thẳng đứng, biểu trưng cho sự sáng suốt, khách quan và tinh thần chịu trách nhiệm với lựa chọn.",
     "sự rõ ràng trong tư duy, giúp bạn cân đo các yếu tố một cách công tâm và trung thực",
     "xu hướng tự phán xét quá khắt khe hoặc bỏ qua góc nhìn khách quan khi đánh giá tình huống"),
    (12, "XII", "The Hanged Man", "Người Treo Ngược", "WATER", 0.2, -0.4,
     ["Đổi góc nhìn", "Tạm dừng", "Buông nhẹ", "Chờ chín muồi"],
     ["Bế tắc", "Trì hoãn vô ích", "Cố chấp"],
     "Nhân vật treo ngược bình thản với vầng sáng quanh đầu, biểu trưng cho sự chấp nhận tạm dừng để nhìn thế giới từ chiều kích khác.",
     "một khoảng dừng có ý thức giúp bạn buông bớt áp lực kiểm soát và khám phá góc nhìn mới mẻ",
     "cảm giác bị mắc kẹt trong sự chờ đợi hoặc do dự không muốn buông một thói quen đã cũ"),
    (13, "XIII", "Death", "Sự Chuyển Hóa", "WATER", 0.3, -0.5,
     ["Khép lại", "Chuyển hóa", "Buông bỏ", "Tái sinh"],
     ["Sợ kết thúc", "Bám víu", "Trì trệ"],
     "Bình minh ló rạng nơi chân trời phía xa khi một chu kỳ cũ khép lại, nhường chỗ cho mảnh đất mới sẵn sàng nảy mầm.",
     "quá trình khép lại tự nhiên một giai đoạn đã hoàn thành vai trò để mở không gian cho sự đổi mới",
     "nỗi lưu luyến khiến bạn giữ lại những điều không còn phù hợp, làm chậm quá trình hồi phục"),
    (14, "XIV", "Temperance", "Điều Độ", "FIRE", 0.8, -0.3,
     ["Hài hòa", "Kiên nhẫn", "Chữa lành", "Trung dung"],
     ["Mất cân bằng", "Vội vã", "Cực đoan"],
     "Thiên sứ rót dòng nước qua lại giữa hai chiếc cốc, biểu trưng cho sự pha trộn nhịp nhàng và nghệ thuật giữ thăng bằng.",
     "nhịp điệu bình ổn, kết hợp hài hòa giữa lý trí và cảm xúc để nuôi dưỡng sự chữa lành",
     "trạng thái nghiêng lệch về một thái cực hoặc mong muốn đốt cháy giai đoạn trong quá trình hồi phục"),
    (15, "XV", "The Devil", "Ám Ảnh", "EARTH", -0.5, 0.2,
     ["Nhận diện ràng buộc", "Thói quen cũ", "Ham muốn", "Tỉnh thức"],
     ["Giải thoát", "Cắt đứt vòng lặp", "Lấy lại tự chủ"],
     "Hai nhân vật đứng bên sợi xích lỏng lẻo, nhắc nhở rằng nhiều giới hạn thực chất đến từ thói quen và nỗi sợ bên trong.",
     "lời mời quan sát trung thực những thói quen, kỳ vọng hoặc mối bận tâm đang chiếm giữ tâm trí bạn",
     "dấu hiệu của sự thức tỉnh, khi bạn nhận ra mình hoàn toàn có thể từng bước nới lỏng các ràng buộc cũ"),
    (16, "XVI", "The Tower", "Tòa Tháp", "FIRE", -0.6, -0.2,
     ["Thức tỉnh đột ngột", "Phá bỏ ảo tưởng", "Chân thật", "Tái thiết"],
     ["Né tránh sự thật", "Sợ biến động", "Giảm chấn"],
     "Tòa tháp đá gặp tia chớp bất ngờ, biểu trưng cho khoảnh khắc những cấu trúc mong manh sụp đổ để lộ nền móng thật.",
     "một sự thay đổi bất ngờ giúp phá bỏ lớp vỏ không còn vững chắc để bạn xây dựng lại trên sự thật",
     "nỗ lực giữ nguyên hiện trạng dù bên trong đã có những rạn nứt cần được nhìn nhận thẳng thắn"),
    (17, "XVII", "The Star", "Ngôi Sao", "AIR", 0.9, -0.3,
     ["Hy vọng", "Phục hồi", "Bình yên", "Cảm hứng"],
     ["Mệt mỏi tinh thần", "Hoài nghi", "Thiếu động lực"],
     "Dưới bầu trời đêm quang đãng với ánh sao tám cánh, nhân vật nhẹ nhàng rót nước xuống mặt hồ và mảnh đất khô cằn.",
     "khoảng thở dịu dàng mang lại cảm giác phục hồi, niềm tin lặng lẽ và nguồn cảm hứng mới",
     "trạng thái mệt mỏi sau thời gian dài nỗ lực khiến bạn tạm quên đi sự nâng đỡ quanh mình"),
    (18, "XVIII", "The Moon", "Mặt Trăng", "WATER", -0.2, 0.2,
     ["Tiềm thức", "Mơ hồ", "Cảm xúc sâu", "Trực giác"],
     ["Sáng tỏ dần", "Tan sương mù", "Đối diện nỗi sợ"],
     "Ánh trăng dịu chiếu xuống con đường uốn lượn giữa hai ngọn tháp, gợi nhắc về những vùng cảm xúc chưa hoàn toàn rõ nét.",
     "giai đoạn mọi thứ còn phủ màn sương, mời bạn điềm tĩnh quan sát cảm xúc thay vì vội tin vào phỏng đoán",
     "lớp sương mù lo âu bắt đầu tan bớt, giúp bạn phân biệt rõ hơn giữa tưởng tượng và thực tế"),
    (19, "XIX", "The Sun", "Mặt Trời", "FIRE", 1.0, 0.3,
     ["Rạng rỡ", "Rõ ràng", "Ấm áp", "Niềm vui giản dị"],
     ["Áp lực tỏa sáng", "Che mờ tạm thời", "Kỳ vọng cao"],
     "Mặt trời tỏa nắng ấm trên bức tường đá và những đóa hướng dương, biểu trưng cho sự minh bạch, sức sống và niềm vui chân thành.",
     "nguồn năng lượng ấm áp, giúp mọi vấn đề trở nên rõ ràng và nuôi dưỡng sự lạc quan lành mạnh",
     "niềm vui vẫn hiện diện nhưng tạm bị che khuất bởi sự mệt mỏi hoặc kỳ vọng quá khắt khe"),
    (20, "XX", "Judgement", "Phán Xét", "FIRE", 0.7, -0.3,
     ["Thức tỉnh", "Tha thứ", "Tổng kết", "Bước ngoặt"],
     ["Tự phê bình", "Do dự", "Chưa buông quá khứ"],
     "Âm vang đánh thức những giá trị ngủ quên, mời gọi sự nhìn lại chặng đường đã qua với lòng bao dung và sự sẵn sàng đổi mới.",
     "khoảnh khắc tổng kết sâu sắc, giúp bạn tha thứ cho sai sót cũ và lắng nghe tiếng gọi giá trị mới",
     "sự tự phán xét khắt khe khiến bạn ngần ngại bước sang một trang mới nhẹ nhàng hơn"),
    (21, "XXI", "The World", "Thế Giới", "EARTH", 1.0, 0.2,
     ["Trọn vẹn", "Hoàn thành", "Hài hòa", "Chu kỳ mới"],
     ["Dang dở", "Thiếu mảnh ghép cuối", "Chậm khép lại"],
     "Vòng nguyệt quế khép kín bao quanh nhân vật đang chuyển động nhịp nhàng, biểu trưng cho sự hoàn tất một hành trình trọn vẹn.",
     "cảm giác đủ đầy, ghi nhận thành quả sau chặng đường dài trước khi mở ra chu kỳ tiếp theo",
     "cảm giác còn một phần nhỏ chưa khép lại trọn vẹn, nhắc bạn ghi nhận những gì đã đi qua"),
]

SUIT_META = {
    "WANDS": ("wands", "Gậy", "FIRE", "cành gậy ô-liu và ngọn lửa sáng kiến", "động lực, sáng kiến và nhiệt huyết hành động"),
    "CUPS": ("cups", "Cốc", "WATER", "chiếc cốc Phục Hưng và dòng nước cảm xúc", "cảm xúc, sự thấu cảm và kết nối nội tâm"),
    "SWORDS": ("swords", "Kiếm", "AIR", "lưỡi kiếm thanh mảnh và làn gió tư duy", "tư duy minh bạch, ranh giới và sự thật"),
    "PENTACLES": ("pentacles", "Tiền", "EARTH", "đồng tiền chạm khắc và vòng lá thực tế", "nền tảng thực tế, sức khỏe và nhịp độ bền vững"),
}

MINOR_RANKS = [
    (1, "1", "Ace", "Át", 0.8, -0.2, "hạt giống khởi nguyên", "sự khơi mở tinh khôi của", "cảm giác ngập ngừng trước hạt giống mới của"),
    (2, "2", "Two", "Hai", 0.5, -0.3, "điểm cân bằng hai chiều", "sự lựa chọn và đối thoại nhịp nhàng trong", "sự phân vân kéo dài giữa hai phương án về"),
    (3, "3", "Three", "Ba", 0.7, -0.3, "sự mở rộng hợp tác", "những bước phát triển đầu tiên và sự cộng hưởng trong", "nhịp phối hợp còn lệch pha hoặc thiếu kiên nhẫn với"),
    (4, "4", "Four", "Bốn", 0.5, -0.2, "nền tảng ổn định", "khoảng nghỉ vững vàng giúp củng cố", "sự trì trệ hoặc bám giữ vùng an toàn quanh"),
    (5, "5", "Five", "Năm", -0.4, 0.1, "những va chạm thử thách", "trạng thái cọ xát hoặc mất cân bằng tạm thời ở", "dấu hiệu hạ nhiệt và tìm lại điểm chung sau căng thẳng ở"),
    (6, "6", "Six", "Sáu", 0.7, -0.2, "sự trao nhận hài hòa", "dòng chảy thuận lợi, ghi nhận và sẻ chia trong", "kỳ vọng chưa cân xứng khi trao và nhận trong"),
    (7, "7", "Seven", "Bảy", 0.3, -0.3, "thử thách kiên định", "nỗ lực giữ vững lập trường và đánh giá lại", "cảm giác quá tải khi phải bảo vệ cùng lúc nhiều mặt của"),
    (8, "8", "Eight", "Tám", 0.6, -0.3, "chuyển động tập trung", "nhịp độ chuyển biến nhanh và sự rèn luyện đều đặn trong", "sự vội vã hoặc cảm giác lặp lại đơn điệu quanh"),
    (9, "9", "Nine", "Chín", 0.5, -0.3, "sự chín muồi cận kề", "thành quả gần kề nhờ sự bền bỉ nuôi dưỡng", "nỗi lo âu hoặc cảnh giác quá mức ngay trước đích của"),
    (10, "10", "Ten", "Mười", 0.4, -0.4, "điểm hoàn tất chu kỳ", "sự khép lại trọn vẹn hoặc gánh vác trọn trách nhiệm với", "dấu hiệu quá tải khi ôm đồm quá nhiều gánh nặng của"),
    (11, "11", "Page", "Tiểu Đồng", 0.6, -0.2, "tinh thần học hỏi tò mò", "một tín hiệu mới mẻ và tâm thế ham học hỏi về", "sự thiếu kinh nghiệm hoặc tin tức chưa rõ ràng quanh"),
    (12, "12", "Knight", "Hiệp Sĩ", 0.6, -0.3, "năng lượng tiến bước", "sự dấn thân nhiệt thành theo đuổi", "nhịp di chuyển quá gấp gáp hoặc thiếu ổn định trong"),
    (13, "13", "Queen", "Hoàng Hậu", 0.8, -0.2, "sự trưởng thành thấu cảm", "sự vững vàng từ bên trong và khả năng nuôi dưỡng", "sự nhạy cảm quá mức hoặc khép lòng tạm thời với"),
    (14, "14", "King", "Quốc Vương", 0.8, -0.3, "tầm nhìn làm chủ điềm tĩnh", "sự chín chắn, trách nhiệm và bản lĩnh điều phối", "xu hướng áp đặt hoặc thiếu linh hoạt khi dẫn dắt"),
]

ACTION_TEMPLATES_UPRIGHT = [
    "Khi đón nhận năng lượng tích cực từ lá bài, bạn có thể thử viết ra một bước nhỏ khả thi nhất cho hôm nay và thực hiện nhẹ nhàng.",
    "Giữa nhịp sống bận rộn hiện tại, hãy dành cho mình một khoảng lặng năm phút để hít thở sâu và ghi nhận điều bạn đang làm tốt.",
    "Khi tâm trí đang có nhiều ý tưởng mở ra, việc tập trung vào một ưu tiên rõ ràng nhất hôm nay sẽ giúp bạn giữ được sự vững vàng.",
    "Để nuôi dưỡng sự bình ổn nội tâm, một bước nhỏ phù hợp lúc này là chia sẻ cảm nhận thật của bạn một cách điềm tĩnh với người tin cậy.",
]

ACTION_TEMPLATES_REVERSED = [
    "Nếu đang thấy chần chừ hoặc nặng lòng trước tình huống hiện tại, hãy dành cho mình một khoảng lặng để nghỉ ngơi trước khi đưa ra lựa chọn.",
    "Khi cảm nhận sự xáo trộn hoặc thiếu rõ ràng, bạn có thể thử viết ngắn gọn những băn khoăn ra giấy để nhìn mọi việc nhẹ nhàng hơn.",
    "Giữa cảm giác quá tải hoặc mất nhịp, một bước nhỏ phù hợp lúc này là thu gọn kỳ vọng trong ngày và hoàn thành một việc đơn giản nhất.",
    "Khi năng lượng đang có dấu hiệu chùng xuống, việc tập trung vào giấc ngủ và chăm sóc nhịp thở hôm nay sẽ giúp bạn dần lấy lại cân bằng.",
]


def count_words(text: str) -> int:
    return len(text.strip().split())


def validate_suggested_action(card_id: str, side: str, text: str) -> None:
    lower = text.lower()
    for bad in FORBIDDEN_PHRASES:
        if bad in lower:
            raise ValueError(f"{card_id}.{side} contains forbidden phrase: {bad}")
    wc = count_words(text)
    if wc < 25 or wc > 40:
        raise ValueError(f"{card_id}.{side} word count {wc} outside 25-40: {text}")


def build_major_card(item: tuple) -> dict:
    (num, roman, name_en, name_vi, element, v_up, v_rev,
     kw_up, kw_rev, symbolism, up_core, rev_core) = item
    cid = f"major_{num:02d}"
    up_action = ACTION_TEMPLATES_UPRIGHT[num % len(ACTION_TEMPLATES_UPRIGHT)]
    rev_action = ACTION_TEMPLATES_REVERSED[num % len(ACTION_TEMPLATES_REVERSED)]
    validate_suggested_action(cid, "upright", up_action)
    validate_suggested_action(cid, "reversed", rev_action)
    return {
        "id": cid,
        "card_number": num,
        "roman_numeral": roman,
        "name_en": name_en,
        "name_vi": name_vi,
        "arcana": "MAJOR",
        "suit": "NONE",
        "element": element,
        "image_path": f"tarot/full/{cid}.webp",
        "thumbnail_path": f"tarot/thumbnails/{cid}.webp",
        "valence": {"upright": v_up, "reversed": v_rev},
        "keywords": {"upright": kw_up, "reversed": kw_rev},
        "symbolism": symbolism,
        "upright": {
            "general": f"{name_vi} phản ánh {up_core}, mời bạn quan sát điều đang chín muồi trong hiện tại với sự tỉnh táo.",
            "love": f"Trong kết nối tình cảm, lá bài gợi mở sự chân thành và {up_core} giữa hai người.",
            "career": f"Ở phương diện công việc, đây là tín hiệu thuận lợi để phát huy {up_core} theo từng bước thực tế.",
            "suggested_action": up_action,
            "reflection_prompt": f"Điều gì ở lá {name_vi} đang phản chiếu rõ nhất trải nghiệm của bạn hôm nay?",
        },
        "reversed": {
            "general": f"Khi đảo ngược, {name_vi} cho thấy {rev_core}, nhắc bạn lùi lại một nhịp để quan sát.",
            "love": f"Trong mối quan hệ, chiều ngược gợi ý sự kiên nhẫn lắng nghe để tháo gỡ {rev_core}.",
            "career": f"Trong công việc, lá bài nhắc về việc rà soát lại nhịp độ khi xuất hiện {rev_core}.",
            "suggested_action": rev_action,
            "reflection_prompt": f"Khoảng lặng nào có thể giúp bạn nhìn nhẹ nhàng hơn khi đối diện với {name_vi} chiều ngược?",
        },
    }


def build_minor_card(suit_key: str, rank: tuple) -> dict:
    prefix, suit_vi, element, motif_vi, domain_vi = SUIT_META[suit_key]
    num, roman, rank_en, rank_vi, v_up, v_rev, rank_motif, up_phrase, rev_phrase = rank
    cid = f"{prefix}_{num:02d}"
    name_en = f"{rank_en} of {suit_key.title()}"
    name_vi = f"{rank_vi} {suit_vi}"
    up_action = ACTION_TEMPLATES_UPRIGHT[num % len(ACTION_TEMPLATES_UPRIGHT)]
    rev_action = ACTION_TEMPLATES_REVERSED[num % len(ACTION_TEMPLATES_REVERSED)]
    validate_suggested_action(cid, "upright", up_action)
    validate_suggested_action(cid, "reversed", rev_action)
    return {
        "id": cid,
        "card_number": num,
        "roman_numeral": roman,
        "name_en": name_en,
        "name_vi": name_vi,
        "arcana": "MINOR",
        "suit": suit_key,
        "element": element,
        "image_path": f"tarot/full/{cid}.webp",
        "thumbnail_path": f"tarot/thumbnails/{cid}.webp",
        "valence": {"upright": v_up, "reversed": v_rev},
        "keywords": {
            "upright": [suit_vi, rank_motif.capitalize(), "Cân bằng", "Hiện diện"],
            "reversed": ["Quá tải", "Chững nhịp", "Cần lắng nghe"],
        },
        "symbolism": f"Hình tượng {motif_vi} đặt trong bố cục {rank_motif}, gợi nhắc về {domain_vi}.",
        "upright": {
            "general": f"{name_vi} khắc họa {up_phrase} {domain_vi}, mang lại góc nhìn thực tế và điềm tĩnh.",
            "love": f"Trong kết nối tình cảm, lá bài gợi mở {up_phrase} sự lắng nghe và tôn trọng lẫn nhau.",
            "career": f"Ở khía cạnh công việc, lá bài phản ánh {up_phrase} nhịp độ phối hợp và tính bền bỉ.",
            "suggested_action": up_action,
            "reflection_prompt": f"Ở khía cạnh {domain_vi}, điều gì đang cần sự chú tâm dịu dàng của bạn lúc này?",
        },
        "reversed": {
            "general": f"Ở chiều ngược, {name_vi} phản ánh {rev_phrase} {domain_vi}, mời bạn tạm chậm lại để cân chỉnh.",
            "love": f"Trong cảm xúc và giao tiếp, chiều ngược gợi nhắc về {rev_phrase} sự thấu hiểu đôi bên.",
            "career": f"Trong công việc, lá bài chỉ ra {rev_phrase} cách phân bổ thời gian và sức lực.",
            "suggested_action": rev_action,
            "reflection_prompt": f"Áp lực nào quanh {domain_vi} mà bạn có thể tạm nới lỏng trong hôm nay?",
        },
    }


def main() -> None:
    cards = [build_major_card(item) for item in MAJOR_ARCANA]
    for suit_key in ("WANDS", "CUPS", "SWORDS", "PENTACLES"):
        for rank in MINOR_RANKS:
            cards.append(build_minor_card(suit_key, rank))

    assert len(cards) == 78, f"Expected 78 cards, got {len(cards)}"
    assert len({c["id"] for c in cards}) == 78, "Duplicate card IDs found"

    deck_payload = {
        "schema_version": "1.1.0",
        "deck_id": "cartavia_renaissance_editorial_v1",
        "language": "vi",
        "cards": cards,
    }

    json_path = Path("app/src/main/assets/tarot/tarot_cards_vi.json")
    json_path.parent.mkdir(parents=True, exist_ok=True)
    json_path.write_text(json.dumps(deck_payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    csv_path = Path("branding/tarot-deck/asset-provenance.csv")
    csv_path.parent.mkdir(parents=True, exist_ok=True)
    fieldnames = [
        "card_id",
        "card_name_en",
        "card_name_vi",
        "arcana",
        "suit",
        "artist_or_source",
        "license_type",
        "commercial_use_approved",
        "approval_date",
        "status",
    ]
    with csv_path.open("w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        for c in cards:
            cid = c["id"]
            writer.writerow({
                "card_id": cid,
                "card_name_en": c["name_en"],
                "card_name_vi": c["name_vi"],
                "arcana": c["arcana"],
                "suit": c["suit"],
                "artist_or_source": "CARTAVIA Art Pipeline (Pending Artwork)",
                "license_type": "Proprietary-CARTAVIA",
                "commercial_use_approved": "false",
                "approval_date": "",
                "status": "PENDING_PROTOTYPE" if cid in PROTOTYPE_IDS else "PENDING_BATCH",
            })

    print(f"Generated {len(cards)} cards in {json_path} and {len(cards)} rows in {csv_path}.")


if __name__ == "__main__":
    import sys
    if "--force-overwrite-curated" not in sys.argv:
        raise SystemExit(
            "ABORTED: tarot_cards_vi.json (v2.3.0) contains curated 78-card semantics. "
            "Pass --force-overwrite-curated only to regenerate from scratch."
        )
    main()
