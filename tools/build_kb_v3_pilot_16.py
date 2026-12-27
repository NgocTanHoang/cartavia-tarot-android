#!/usr/bin/env python3
"""
CARTAVIA G4.11 — Hand-Crafted 16-Card Pilot Knowledge Base V3.0 Builder.
Writes normalized JSON files to app/src/main/assets/tarot/v3/pilot_16/
without modifying V2.3 assets under app/src/main/assets/tarot/*.json.
"""
import csv
import hashlib
import json
from pathlib import Path

OUT_DIR = Path("research/cartavia-slm/datasets/kb_v3_pilot_16")
PROVENANCE_CSV = Path("branding/tarot-deck/asset-provenance.csv")
ROOT_TAROT = Path("app/src/main/assets/tarot")

def load_approved_artwork_ids():
    approved = set()
    if PROVENANCE_CSV.exists():
        with PROVENANCE_CSV.open(encoding="utf-8-sig") as f:
            for row in csv.DictReader(f):
                if row.get("status", "").strip().upper() == "APPROVED":
                    approved.add(row["card_id"].strip())
    return approved

# 16 representative pilot cards — every single field hand-crafted for G4.11 editorial quality.
PILOT_CARDS = [
    {
        "card_id": "major_00", "name_en": "The Fool", "arcana": "MAJOR", "suit": "NONE", "rank": 0, "element": "AIR",
        "symbolism": [
            ("sym_major_00_cliff", "Nhân vật trẻ đứng bên rìa vách đá với tay nải gọn nhẹ và ánh mắt hướng lên.", "Tinh thần cởi mở trước điều chưa biết nhưng vẫn cần ý thức về bước chân thực tế."),
            ("sym_major_00_rose", "Đóa hoa hồng trắng trên tay nhân vật trẻ.", "Ý định trong sáng và sự khởi đầu chưa bị vướng bận bởi định kiến cũ."),
        ],
        "upright": {
            "valence": 0.75, "concepts": ["BEGINNING", "EXPLORATION"], "supporting": ["COURAGE", "ADAPTABILITY"],
            "tags": ["new_start", "curiosity", "openness"],
            "core": "Sự khởi đầu mới với tâm thế cởi mở, tò mò và sẵn sàng học qua trải nghiệm.",
            "boundaries": ["Không đồng nghĩa với việc bỏ qua rủi ro thực tế hoặc chuẩn bị tối thiểu."],
            "forbidden": ["Không dự đoán chắc chắn thành công ngay khi bắt đầu."],
            "ctx": {
                "GENERAL": ("Một hướng đi hoặc giai đoạn mới mở ra, khuyến khích thử nghiệm có ý thức thay vì chờ mọi thứ hoàn hảo.", [], []),
                "LOVE": ("Sự cởi mở giúp bạn bước vào kết nối bằng thái độ tự nhiên và ít định kiến từ chuyện cũ.", ["love_first_date"], ["Với người mới quen, một buổi trò chuyện nhẹ nhàng thường dễ tạo cảm giác an toàn hơn."]),
                "CAREER": ("Phù hợp để thử sức với vai trò, kỹ năng hoặc dự án mới ở quy mô vừa sức để tích lũy kinh nghiệm.", ["career_pivot", "career_job_search"], []),
                "FAMILY": ("Sẵn sàng lắng nghe góc nhìn khác biệt trong nhà với tinh thần ít phòng thủ hơn.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Cho phép bản thân làm người mới học, không tự gây áp lực phải biết sẵn mọi câu trả lời.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.35, "nuance": "RECONSIDERATION", "concepts": ["UNCERTAINTY", "EXPECTATIONS"], "supporting": ["GROUNDING", "PATIENCE"],
            "tags": ["hesitation", "impulsiveness", "unpreparedness"],
            "core": "Sự chững lại giữa nỗi ngại bước tới và nguy cơ vội vàng thiếu chuẩn bị.",
            "boundaries": ["Không xem là điềm xui khiến mọi khởi đầu thất bại."],
            "forbidden": ["Không khẳng định người dùng chắc chắn sẽ mắc sai lầm nghiêm trọng."],
            "ctx": {
                "GENERAL": ("Bạn có thể đang phân vân giữa muốn đổi mới và lo mình chưa đủ vững vàng để bắt đầu.", [], []),
                "LOVE": ("Nên chậm lại trước những kỳ vọng hoặc lời hứa sớm nếu hai người vẫn đang tìm hiểu nhịp sống của nhau.", ["love_first_date", "love_reconciliation"], []),
                "CAREER": ("Trước khi đổi hướng hoặc nhận cam kết lớn, nên kiểm tra lại thông tin cơ bản và kế hoạch dự phòng.", ["career_pivot", "career_job_search"], []),
                "FAMILY": ("Sự nóng vội trong phản ứng dễ khiến câu chuyện nhỏ trở nên căng thẳng hơn mức cần thiết.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Cảm giác chần chừ đôi khi là lời nhắc bạn cần thêm dữ kiện thay vì ép mình quyết ngay.", ["growth_lost_direction"], []),
            },
        },
    },
    {
        "card_id": "major_09", "name_en": "The Hermit", "arcana": "MAJOR", "suit": "NONE", "rank": 9, "element": "EARTH",
        "symbolism": [
            ("sym_major_09_lantern", "Chiếc đèn lồng giơ cao tỏa ánh sáng nhỏ trong đêm tối.", "Sự soi chiếu từng bước vừa đủ thay vì cố nhìn thấu toàn bộ tương lai xa."),
            ("sym_major_09_staff", "Cây gậy chống bằng gỗ mộc trên tay người lữ hành.", "Điểm tựa nội tại được tích lũy từ kinh nghiệm và sự điềm tĩnh."),
        ],
        "upright": {
            "valence": 0.45, "concepts": ["INTROSPECTION", "CLARITY"], "supporting": ["SELF_DISCOVERY", "PATIENCE"],
            "tags": ["solitude", "reflection", "guidance"],
            "core": "Khoảng lặng chủ động để tự suy ngẫm và xác định lại điều thực sự quan trọng.",
            "boundaries": ["Không khuyến khích cắt đứt hoàn toàn với mạng lưới hỗ trợ xã hội."],
            "forbidden": ["Không khẳng định người dùng phải cô độc mới trưởng thành."],
            "ctx": {
                "GENERAL": ("Bớt nhiễu động bên ngoài giúp bạn phân biệt rõ nhu cầu thật của mình với kỳ vọng của người khác.", [], []),
                "LOVE": ("Dành không gian riêng lành mạnh giúp mỗi người hiểu rõ mong muốn cá nhân trước khi bàn chuyện dài hạn.", ["love_reconciliation", "love_breakup"], []),
                "CAREER": ("Hữu ích để rà soát lại hướng đi chuyên môn, trau dồi chiều sâu thay vì chạy theo quá nhiều lời khuyên.", ["career_pivot", "career_job_search"], []),
                "FAMILY": ("Giữ khoảng nghỉ ngắn khi bất đồng giúp bạn trả lời bình tĩnh thay vì phản ứng theo thói quen cũ.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Thời điểm phù hợp để viết ra suy nghĩ, nhìn lại bài học cũ và sắp xếp lại ưu tiên sống.", ["growth_lost_direction"], []),
            },
        },
        "reversed": {
            "valence": -0.45, "nuance": "EXCESS", "concepts": ["INNER_CONFLICT", "CONNECTION"], "supporting": ["VULNERABILITY", "MUTUAL_SUPPORT"],
            "tags": ["isolation", "overthinking", "withdrawal"],
            "core": "Nguy cơ thu mình quá mức khiến suy nghĩ quẩn quanh và xa rời điểm tựa thực tế.",
            "boundaries": ["Không gán nhãn tâm lý hoặc chẩn đoán trầm cảm."],
            "forbidden": ["Không nói người dùng đang bị mọi người bỏ rơi."],
            "ctx": {
                "GENERAL": ("Im lặng kéo dài có thể biến từ sự nghỉ ngơi thành cảm giác cô lập nếu thiếu chia sẻ.", [], []),
                "LOVE": ("Giữ kín thắc mắc quá lâu dễ khiến khoảng cách giữa hai người rộng dần dù chưa ai muốn vậy.", ["love_long_distance", "love_conflict"], []),
                "CAREER": ("Tự xoay xở mọi khó khăn một mình dễ làm chậm tiến độ; một góp ý từ người có kinh nghiệm sẽ thực tế hơn.", ["career_job_search", "career_colleague_conflict"], []),
                "FAMILY": ("Tách khỏi đối thoại quá lâu trong gia đình có thể làm hiểu lầm tồn đọng lâu hơn cần thiết.", ["family_care_distance", "family_disagreement"], []),
                "PERSONAL_GROWTH": ("Khi tự suy nghĩ lặp lại mà không thêm góc nhìn mới, việc nói chuyện với một người tin cậy có thể giúp nhẹ đầu hơn.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "major_16", "name_en": "The Tower", "arcana": "MAJOR", "suit": "NONE", "rank": 16, "element": "FIRE",
        "symbolism": [
            ("sym_major_16_lightning", "Tia chớp đánh thẳng vào đỉnh tháp đá cao trên vách núi.", "Sự thật hoặc biến chuyển bất ngờ làm lộ rõ nền móng không còn bền vững."),
            ("sym_major_16_foundation", "Những viên gạch rơi khỏi cấu trúc cao khi mặt đất đá vẫn còn nguyên.", "Điều sụp đổ là lớp vỏ cũ kỹ, không phải toàn bộ khả năng xây dựng lại."),
        ],
        "upright": {
            "valence": -0.75, "concepts": ["TRANSFORMATION", "CLARITY"], "supporting": ["TRUTH" if False else "ACCOUNTABILITY", "ACCEPTANCE"],
            "tags": ["disruption", "awakening", "structural_change"],
            "core": "Sự xáo trộn đột ngột buộc một cấu trúc hoặc giả định cũ không còn phù hợp phải bộc lộ rõ.",
            "boundaries": ["Không dự báo tai nạn, thiên tai hay mất mát vật chất cụ thể."],
            "forbidden": ["Không nói người dùng sắp gặp biến cố không thể tránh khỏi."],
            "ctx": {
                "GENERAL": ("Một thay đổi ngoài dự tính có thể làm bạn choáng ngợp lúc đầu, nhưng giúp nhận diện phần nền móng nào cần xây lại vững hơn.", [], []),
                "LOVE": ("Những điều né tránh lâu ngày có thể bật ra thành cuộc trao đổi thẳng thắn, buộc hai người nhìn lại sự trung thực trong kết nối.", ["love_conflict", "love_breakup"], []),
                "CAREER": ("Một giả định về công việc hoặc kế hoạch có thể không còn đúng, cần cập nhật lại phương án theo thực tế mới.", ["career_pivot", "career_colleague_conflict"], []),
                "FAMILY": ("Bất đồng bị dồn nén lâu có thể bùng lên rõ nét, mở ra yêu cầu đặt lại ranh giới và cách giao tiếp trong nhà.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Khi niềm tin cũ lung lay, bạn có cơ hội gột bỏ kỳ vọng không còn phản ánh con người hiện tại.", ["growth_crisis_recovery"], []),
            },
        },
        "reversed": {
            "valence": -0.40, "nuance": "RESISTANCE", "concepts": ["LETTING_GO", "ADAPTABILITY"], "supporting": ["INNER_CONFLICT", "ACCEPTANCE"],
            "tags": ["avoidance", "delayed_change", "gradual_shift"],
            "core": "Sự chần chừ trước một thay đổi khó tránh hoặc quá trình điều chỉnh diễn ra âm ỉ từ bên trong.",
            "boundaries": ["Không đồng nghĩa với việc thảm họa chỉ bị hoãn lại để ập đến mạnh hơn."],
            "forbidden": ["Không dùng ngôn từ đe dọa về hậu quả tất yếu."],
            "ctx": {
                "GENERAL": ("Thay vì đợi biến động lớn mới phản ứng, bạn có thể chủ động sửa những vết nứt nhỏ ngay từ lúc này.", [], []),
                "LOVE": ("Nỗi ngại nói ra sự thật khiến căng thẳng âm ỉ kéo dài; trao đổi từng phần nhỏ sẽ dễ chịu hơn giữ kín.", ["love_conflict", "love_reconciliation"], []),
                "CAREER": ("Bạn có thể đã cảm thấy mô hình làm việc hiện tại chưa phù hợp nhưng vẫn giữ nguyên vì quen thuộc.", ["career_pivot"], []),
                "FAMILY": ("Việc cố giữ vẻ yên ổn bề mặt đôi khi khiến sự mệt mỏi trong gia đình tích tụ khó gỡ.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Giai đoạn thích nghi lại sau một biến động, nơi những góc nhìn mới đang dần trở nên ổn định.", ["growth_crisis_recovery"], []),
            },
        },
    },
    {
        "card_id": "major_17", "name_en": "The Star", "arcana": "MAJOR", "suit": "NONE", "rank": 17, "element": "AIR",
        "symbolism": [
            ("sym_major_17_waters", "Nhân vật đổ nước đều đặn xuống cả mặt hồ và nền đất.", "Sự cân bằng giữa nuôi dưỡng cảm xúc và giữ hành động thực tế."),
            ("sym_major_17_stars", "Bầu trời đêm với ngôi sao lớn sáng rõ ở trung tâm.", "Điểm định hướng dịu dàng xuất hiện sau giai đoạn mịt mù hoặc căng thẳng."),
        ],
        "upright": {
            "valence": 0.85, "concepts": ["RECOVERY", "TRUST"], "supporting": ["SELF_COMPASSION", "RENEWAL"],
            "tags": ["hope", "calm", "renewal"],
            "core": "Niềm tin thực tế và cảm giác dịu lại sau giai đoạn căng thẳng hoặc biến động.",
            "boundaries": ["Không hứa hẹn phép màu giải quyết vấn đề mà không cần hành động."],
            "forbidden": ["Không khẳng định chắc chắn điều mong muốn sẽ thành hiện thực."],
            "ctx": {
                "GENERAL": ("Sau những xáo trộn, tâm thế bình tĩnh giúp bạn nhìn rõ hướng phục hồi và điều gì đáng tiếp tục vun đắp.", [], []),
                "LOVE": ("Cơ hội vun đắp lại lòng tin thông qua sự chân thành và trao đổi đều đặn giữa hai người.", ["love_reconciliation", "love_first_date"], []),
                "CAREER": ("Giữ tinh thần ổn định và tiếp tục hoàn thiện năng lực từng bước ngay cả khi kết quả chưa đến ngay.", ["career_job_search", "career_interview"], []),
                "FAMILY": ("Không khí cởi mở hơn giúp các thành viên có thể nói chuyện thiện chí sau quãng thời gian căng thẳng.", ["family_reconciliation", "family_celebration"], []),
                "PERSONAL_GROWTH": ("Ghi nhận sức bền của bản thân và nuôi dưỡng lại cảm hứng sống theo nhịp độ chậm rãi.", ["growth_crisis_recovery", "growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.35, "nuance": "INTERNALIZATION", "concepts": ["SELF_TRUST", "UNCERTAINTY"], "supporting": ["REST", "SELF_COMPASSION"],
            "tags": ["discouragement", "low_confidence", "disconnection"],
            "core": "Cảm giác hụt hơi tạm thời khi chưa thấy kết quả rõ rệt, khiến niềm tin vào bản thân dao động.",
            "boundaries": ["Không xem là mất hết hy vọng hoặc bế tắc vĩnh viễn."],
            "forbidden": ["Không khẳng định người dùng sẽ thất bại lâu dài."],
            "ctx": {
                "GENERAL": ("Sự nản lòng lúc này phản ánh nhu cầu nghỉ ngơi và nạp lại năng lượng nhiều hơn là bằng chứng bạn đi sai hướng.", [], []),
                "LOVE": ("Kỳ vọng quá khắt khe dễ làm bạn khép lòng trước những tín hiệu quan tâm nhỏ bé nhưng chân thật.", ["love_breakup", "love_long_distance"], []),
                "CAREER": ("Khi nỗ lực chưa có hồi đáp nhanh, hãy bám vào các mốc kiểm chứng nhỏ để không đánh mất sự tự tin.", ["career_job_search"], []),
                "FAMILY": ("Cảm giác mệt mỏi vì khác biệt quan điểm có thể làm bạn khó nhìn thấy thiện chí vốn có từ người thân.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Học cách chăm sóc lại niềm tin từ bên trong thay vì phụ thuộc hoàn toàn vào sự công nhận bên ngoài.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "wands_01", "name_en": "Ace of Wands", "arcana": "MINOR", "suit": "WANDS", "rank": 1, "element": "FIRE",
        "symbolism": [
            ("sym_wands_01_branch", "Nhánh gỗ nảy chồi xanh vươn lên giữa ánh sáng ấm.", "Nguồn hứng khởi sáng tạo mới cần được chăm sóc để thành hình."),
            ("sym_wands_01_hand", "Bàn tay nắm chắc thanh gậy giữa khoảng trời rộng.", "Sự chủ động nắm bắt cơ hội thử nghiệm ban đầu."),
        ],
        "upright": {
            "valence": 0.80, "concepts": ["CREATIVE_SPARK", "BEGINNING"], "supporting": ["COURAGE", "PERSONAL_AGENCY"],
            "tags": ["initiative", "inspiration", "vitality"],
            "core": "Nguồn hứng khởi và động lực khởi xướng một ý tưởng hoặc hành động mới.",
            "boundaries": ["Cần kế hoạch thực tế để duy trì sau giai đoạn hào hứng ban đầu."],
            "forbidden": ["Không bảo đảm ý tưởng sẽ thành công về tài chính."],
            "ctx": {
                "GENERAL": ("Một tia sáng ý tưởng xuất hiện; biến nó thành bước thử nghiệm nhỏ sẽ giúp bạn kiểm chứng sức sống của nó.", [], []),
                "LOVE": ("Năng lượng cởi mở, chủ động tạo điều kiện cho những khởi đầu hoặc làm mới cách quan tâm nhau.", ["love_first_date", "love_reconciliation"], []),
                "CAREER": ("Động lực tốt để đề xuất sáng kiến, mở dự án phụ hoặc khởi động mục tiêu học kỹ năng mới.", ["career_pivot", "career_promotion"], []),
                "FAMILY": ("Thử đề xuất một hoạt động gắn kết đơn giản giúp không khí trong nhà thêm sinh động.", ["family_celebration"], []),
                "PERSONAL_GROWTH": ("Theo đuổi điều khiến bạn tò mò một cách lành mạnh để khơi lại cảm giác hứng thú sống.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.30, "nuance": "DELAY", "concepts": ["TIMING", "PRIORITIZATION"], "supporting": ["REST", "CLARITY"],
            "tags": ["stalled_start", "low_energy", "scattered_focus"],
            "core": "Hứng khởi còn mờ nhạt hoặc bị phân tán, khiến khó bắt đầu hành động dứt khoát.",
            "boundaries": ["Không đồng nghĩa với thiếu năng lực sáng tạo."],
            "forbidden": ["Không phán xét người dùng là lười biếng."],
            "ctx": {
                "GENERAL": ("Trước khi ép mình bứt tốc, nên kiểm tra xem thể lực và mục tiêu có đang rõ ràng hay chưa.", [], []),
                "LOVE": ("Khi nhiệt tình chưa đồng đều từ hai phía, việc chờ thêm nhịp hiểu nhau tự nhiên thường bền vững hơn.", ["love_first_date"], []),
                "CAREER": ("Ý tưởng chưa chín hoặc bị vướng lịch trình khác; thu hẹp phạm vi thử nghiệm sẽ dễ khởi động hơn.", ["career_pivot", "career_job_search"], []),
                "FAMILY": ("Nếu mọi người còn bận rộn hoặc mệt mỏi, để kế hoạch chung lui lại một dịp phù hợp hơn sẽ nhẹ nhàng hơn.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Cảm giác chùng động lực có thể là dấu hiệu bạn cần nghỉ ngắn để nạp lại sự tập trung.", ["growth_lost_direction"], []),
            },
        },
    },
    {
        "card_id": "wands_08", "name_en": "Eight of Wands", "arcana": "MINOR", "suit": "WANDS", "rank": 8, "element": "FIRE",
        "symbolism": [
            ("sym_wands_08_flight", "Tám thanh gậy bay song song chéo qua bầu trời quang đãng.", "Chuyển động nhanh và dòng thông tin dồn dập khi vật cản tạm lùi lại."),
            ("sym_wands_08_sky", "Nền trời thoáng mở phía trên vùng đất xanh.", "Sự hanh thông cần đi kèm kiểm soát hướng rơi của từng việc."),
        ],
        "upright": {
            "valence": 0.70, "concepts": ["ADAPTABILITY", "PRIORITIZATION"], "supporting": ["COMMUNICATION", "TIMING"],
            "tags": ["momentum", "speed", "updates"],
            "core": "Nhịp độ chuyển động tăng nhanh cùng nhiều thông tin cần phản hồi gọn gàng.",
            "boundaries": ["Nhanh không đồng nghĩa với phải quyết định vội mọi thứ."],
            "forbidden": ["Không dự đoán tin nhắn hoặc thư mời cụ thể chắc chắn sẽ tới trong ngày."],
            "ctx": {
                "GENERAL": ("Các diễn biến có xu hướng nối tiếp nhanh; phân biệt việc cần xử lý ngay với việc chờ được sẽ giảm sai sót.", [], []),
                "LOVE": ("Sự cởi mở và phản hồi rõ ràng giúp cuộc trò chuyện giữa hai người diễn ra suôn sẻ và giàu sức sống.", ["love_long_distance", "love_first_date"], []),
                "CAREER": ("Giai đoạn cần gọn gàng trong trao đổi và bám sát tiến độ khi nhiều đầu việc có thể dồn gần nhau.", ["career_interview", "career_promotion"], []),
                "FAMILY": ("Trao đổi thẳng và ngắn gọn giúp các thành viên phối hợp lịch trình hoặc kế hoạch chung trôi chảy hơn.", ["family_celebration"], []),
                "PERSONAL_GROWTH": ("Nắm bắt đà hăng hái hiện có để hoàn tất một việc đã trì hoãn khá lâu.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.30, "nuance": "DELAY", "concepts": ["PATIENCE", "COMMUNICATION"], "supporting": ["CLARITY", "TIMING"],
            "tags": ["delay", "miscommunication", "bottleneck"],
            "core": "Sự trì hoãn hoặc gián đoạn trong quá trình tiến triển.",
            "boundaries": ["Không coi chậm trễ là từ chối hay dấu hiệu kết thúc."],
            "forbidden": ["Không bịa ra sự cố tin nhắn hoặc cuộc gọi nếu người dùng không nêu."],
            "ctx": {
                "GENERAL": ("Nhịp xử lý có thể chậm lại so với mong đợi; kiểm tra lại chi tiết quan trọng giúp tránh hiểu sai.", [], []),
                "LOVE": ("Thông tin giữa hai người có thể chưa được truyền đạt đầy đủ.", ["love_long_distance", "love_conflict"], ["Một tin nhắn ngắn đôi khi khiến người đọc hiểu khác ý định ban đầu."]),
                "CAREER": ("Phản hồi hoặc tiến độ có thể tạm nghẽn; tập trung vào phần việc bạn chủ động kiểm soát được trước.", ["career_job_search", "career_interview"], []),
                "FAMILY": ("Lời nói vội trong lúc bận rộn dễ bỏ sót ý chính, khiến hai bên hiểu chưa trọn vẹn ý nhau.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Khoảng chậm bất ngờ là cơ hội kiểm tra lại mục tiêu thay vì cố đẩy nhanh trong mệt mỏi.", ["growth_lost_direction"], []),
            },
        },
    },
    {
        "card_id": "wands_10", "name_en": "Ten of Wands", "arcana": "MINOR", "suit": "WANDS", "rank": 10, "element": "FIRE",
        "symbolism": [
            ("sym_wands_10_bundle", "Người mang bó mười thanh gậy nặng che khuất tầm nhìn phía trước.", "Ôm đồm quá nhiều trách nhiệm dễ làm mờ đi hướng đi cốt lõi."),
            ("sym_wands_10_town", "Mái nhà ở cuối con đường phía xa.", "Mục tiêu đã gần nhưng cần phân bổ sức bền hợp lý để về tới nơi."),
        ],
        "upright": {
            "valence": -0.45, "concepts": ["RESPONSIBILITY", "PRIORITIZATION"], "supporting": ["BOUNDARIES", "REST"],
            "tags": ["overburden", "fatigue", "duty"],
            "core": "Áp lực từ việc gánh quá nhiều trách nhiệm hoặc đầu việc cùng một lúc.",
            "boundaries": ["Không xem mệt mỏi là dấu hiệu yếu kém cá nhân."],
            "forbidden": ["Không đưa chẩn đoán kiệt sức y khoa."],
            "ctx": {
                "GENERAL": ("Gánh nặng hiện tại nhắc bạn rà xem phần nào thực sự thuộc trách nhiệm của mình và phần nào có thể chia sẻ.", [], []),
                "LOVE": ("Cảm giác một phía tự gánh phần duy trì kết nối dễ tích tụ bực bội ngầm nếu không nói rõ nhu cầu hỗ trợ.", ["love_conflict", "love_long_distance"], []),
                "CAREER": ("Khối lượng việc dày đặc dễ khiến bạn chỉ kịp xử lý bề mặt; ưu tiên việc trọng tâm sẽ bền sức hơn.", ["career_promotion", "career_colleague_conflict"], []),
                "FAMILY": ("Chăm lo quá nhiều việc chung mà quên nghỉ ngơi dễ làm bạn trở nên căng thẳng với chính người thân.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Ghi nhận sự bền bỉ đã qua, đồng thời cho phép mình đặt bớt những kỳ vọng không cần thiết.", ["growth_crisis_recovery"], []),
            },
        },
        "reversed": {
            "valence": 0.25, "nuance": "RELEASE", "concepts": ["LETTING_GO", "REST"], "supporting": ["SELF_COMPASSION", "DELEGATION" if False else "BOUNDARIES"],
            "tags": ["release", "delegation", "relief"],
            "core": "Cơ hội buông bớt gánh nặng không thuộc về mình và thiết lập lại giới hạn sức lực.",
            "boundaries": ["Giảm tải không đồng nghĩa với vô trách nhiệm."],
            "forbidden": ["Không yêu cầu người dùng bỏ ngang mọi cam kết."],
            "ctx": {
                "GENERAL": ("Bắt đầu nhận ra việc nào nên buông hoặc lùi lại giúp nhịp sống bớt căng cứng hơn.", [], []),
                "LOVE": ("Sẵn sàng chia sẻ trách nhiệm cảm xúc giúp cả hai bớt áp lực phải tự làm mọi thứ.", ["love_conflict", "love_reconciliation"], []),
                "CAREER": ("Thử nhờ hỗ trợ, dời hạn hợp lý hoặc bỏ bớt đầu việc ít giá trị để lấy lại chiều sâu công việc.", ["career_promotion"], []),
                "FAMILY": ("Trao đổi thẳng về giới hạn thời gian giúp sự quan tâm gia đình trở nên bền bỉ hơn.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Tự cho phép mình không phải chứng minh giá trị bằng cách chịu đựng quá tải.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "cups_02", "name_en": "Two of Cups", "arcana": "MINOR", "suit": "CUPS", "rank": 2, "element": "WATER",
        "symbolism": [
            ("sym_cups_02_chalices", "Hai chiếc cốc hướng về nhau ở vị trí ngang bằng.", "Sự tôn trọng lẫn nhau và trao đổi có đi có lại."),
            ("sym_cups_02_staff", "Cây trượng có đôi cánh vươn lên giữa hai nhân vật.", "Sự đồng điệu được nuôi dưỡng trên nền tảng thiện chí và bình đẳng."),
        ],
        "upright": {
            "valence": 0.85, "concepts": ["CONNECTION", "MUTUAL_SUPPORT"], "supporting": ["TRUST", "COMMUNICATION"],
            "tags": ["partnership", "harmony", "respect"],
            "core": "Sự kết nối cân bằng dựa trên thiện chí, lắng nghe và tôn trọng lẫn nhau.",
            "boundaries": ["Không đồng nghĩa hai người sẽ luôn đồng ý mọi điều."],
            "forbidden": ["Không bảo đảm mối quan hệ là tri kỷ trọn đời."],
            "ctx": {
                "GENERAL": ("Một mối hợp tác hoặc đồng hành có triển vọng khi cả hai cùng đầu tư sự chân thành ngang nhau.", [], []),
                "LOVE": ("Không khí dễ chịu để nuôi dưỡng sự thấu hiểu hai chiều thông qua chia sẻ thật và tôn trọng ranh giới.", ["love_first_date", "love_reconciliation", "love_proposal"], []),
                "CAREER": ("Thuận lợi cho việc phối hợp làm việc nhóm hai người và thống nhất rõ kỳ vọng với đồng nghiệp hoặc người hướng dẫn.", ["career_interview", "career_colleague_conflict"], []),
                "FAMILY": ("Cơ hội kéo gần khoảng cách với một người thân qua cuộc trò chuyện riêng tư và bình tĩnh.", ["family_reconciliation"], []),
                "PERSONAL_GROWTH": ("Xây dựng sự hòa hợp giữa lý trí và cảm xúc bên trong chính mình.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.40, "nuance": "IMBALANCE", "concepts": ["BOUNDARIES", "COMMUNICATION"], "supporting": ["INNER_CONFLICT", "EXPECTATIONS"],
            "tags": ["disharmony", "asymmetry", "misalignment"],
            "core": "Sự lệch nhịp trong trao đổi hoặc cảm giác cho đi và nhận lại chưa cân bằng.",
            "boundaries": ["Không khẳng định đối phương thiếu thiện chí hoặc phản bội."],
            "forbidden": ["Không suy đoán suy nghĩ bí mật của người kia."],
            "ctx": {
                "GENERAL": ("Cần kiểm tra lại xem kỳ vọng của các bên đã thực sự được nói rõ và thống nhất hay chưa.", [], []),
                "LOVE": ("Một bên có thể đang cố gồng hơn để giữ hòa khí; đối thoại dịu dàng sẽ giúp hai người nhìn lại sự cân bằng.", ["love_conflict", "love_long_distance"], []),
                "CAREER": ("Sự hiểu lệch về vai trò hoặc trách nhiệm chung cần được làm rõ trên tinh thần công việc.", ["career_colleague_conflict"], []),
                "FAMILY": ("Khoảng cách cảm xúc dễ tăng khi mỗi người chỉ giữ quan điểm của riêng mình mà chưa kịp lắng nghe hết.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Chú ý những lúc bạn tự mâu thuẫn giữa điều mình mong muốn và điều mình đang đồng ý làm.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "cups_05", "name_en": "Five of Cups", "arcana": "MINOR", "suit": "CUPS", "rank": 5, "element": "WATER",
        "symbolism": [
            ("sym_cups_05_spilled", "Ba chiếc cốc đổ phía trước mặt nhân vật.", "Nỗi buồn và sự tiếc nuối chính đáng trước điều không diễn ra như kỳ vọng."),
            ("sym_cups_05_standing", "Hai chiếc cốc vẫn đứng nguyên phía sau lưng cùng cây cầu xa.", "Những nguồn lực và điểm tựa vẫn còn hiện hữu khi bạn sẵn sàng quay lại nhìn."),
        ],
        "upright": {
            "valence": -0.60, "concepts": ["ACCEPTANCE", "EMOTIONAL_AWARENESS"], "supporting": ["SELF_COMPASSION", "EXPECTATIONS"],
            "tags": ["grief", "regret", "disappointment"],
            "core": "Sự tiếc nuối và hụt hẫng khiến tầm nhìn tạm thời dồn hết vào phần đã mất.",
            "boundaries": ["Không phủ nhận nỗi buồn nhưng nhắc rằng phần còn lại vẫn chưa mất hết."],
            "forbidden": ["Không phán đoán tâm trạng sẽ u ám mãi mãi."],
            "ctx": {
                "GENERAL": ("Cho phép mình buồn một khoảng vừa đủ rồi từng bước quay lại nhìn những gì còn đang đứng vững.", [], []),
                "LOVE": ("Nỗi thất vọng sau tổn thương hoặc chia xa cần được thừa nhận thay vì ép bản thân vui ngay.", ["love_breakup", "love_conflict"], []),
                "CAREER": ("Một kết quả chưa như ý dễ khiến bạn phủ nhận cả quá trình cố gắng; tách thất bại đơn lẻ khỏi giá trị bản thân.", ["career_job_search", "career_interview"], []),
                "FAMILY": ("Tập trung quá nhiều vào điều chưa trọn vẹn trong gia đình có thể làm mờ những sự quan tâm thầm lặng khác.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Cho phép bản thân buồn đúng mức thay vì tự trách quá khứ, để dần nhận ra những điều tốt vẫn còn ở lại.", ["growth_sadness"], []),
            },
        },
        "reversed": {
            "valence": 0.30, "nuance": "RECOVERY", "concepts": ["RECOVERY", "PERSPECTIVE_SHIFT"], "supporting": ["ACCEPTANCE", "SELF_COMPASSION"],
            "tags": ["healing", "moving_on", "acceptance"],
            "core": "Cảm giác tiếc nuối bắt đầu dịu dần, mở ra khả năng nhìn thấy phần còn lại.",
            "boundaries": ["Phục hồi diễn ra từng bước, không ép bỏ qua cảm xúc còn sót."],
            "forbidden": ["Không bảo đảm người dùng đã hoàn toàn vượt qua mất mát."],
            "ctx": {
                "GENERAL": ("Sự chuyển hướng từ tự trách sang ghi nhận những điểm tựa còn đang có sẵn xung quanh.", [], []),
                "LOVE": ("Bớt mắc kẹt vào điều đã lỡ và mở lòng hơn với việc chăm sóc lại bản thân hoặc kết nối mới.", ["love_breakup", "love_reconciliation"], []),
                "CAREER": ("Có thể rút kinh nghiệm thực tế từ kết quả chưa đạt mà không giữ cảm giác nặng nề quá lâu.", ["career_job_search", "career_pivot"], []),
                "FAMILY": ("Thái độ bao dung hơn giúp hai bên bớt nhắc lại chuyện cũ và hướng về cách ứng xử hiện tại.", ["family_reconciliation"], []),
                "PERSONAL_GROWTH": ("Bắt đầu chấp nhận chuyện đã qua như một phần kinh nghiệm thay vì gánh nặng định nghĩa bản thân.", ["growth_crisis_recovery", "growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "cups_08", "name_en": "Eight of Cups", "arcana": "MINOR", "suit": "CUPS", "rank": 8, "element": "WATER",
        "symbolism": [
            ("sym_cups_08_stacked", "Tám chiếc cốc xếp gọn nhưng để lại một khoảng trống.", "Cảm giác đã đầu tư nhiều nhưng bên trong vẫn còn điều chưa trọn vẹn."),
            ("sym_cups_08_path", "Nhân vật rời đi về phía dãy núi cao dưới ánh trăng.", "Quyết định tìm ý nghĩa chân thật hơn dù đường phía trước chưa rõ hết."),
        ],
        "upright": {
            "valence": -0.15, "concepts": ["TRANSITION", "LETTING_GO"], "supporting": ["SELF_DISCOVERY", "COURAGE"],
            "tags": ["departure", "reassessment", "meaning"],
            "core": "Sự rời khỏi điều quen thuộc không còn nuôi dưỡng được ý nghĩa bên trong.",
            "boundaries": ["Không bắt buộc phải cắt đứt vội vàng khi chưa cân nhắc thực tế."],
            "forbidden": ["Không khẳng định người dùng phải bỏ việc hay chia tay."],
            "ctx": {
                "GENERAL": ("Lắng nghe dấu hiệu rằng bạn đã sẵn sàng bước ra khỏi một thói quen hoặc hoàn cảnh không còn phù hợp.", [], []),
                "LOVE": ("Cân nhắc trung thực xem kết nối hiện tại có còn đủ sự đồng hành cảm xúc hay chỉ đang duy trì vì thói quen.", ["love_breakup"], []),
                "CAREER": ("Cảm giác chững động lực trong môi trường cũ gợi ý tìm hiểu một hướng đi phù hợp giá trị cá nhân hơn.", ["career_pivot"], []),
                "FAMILY": ("Tạo khoảng cách tôn trọng để trưởng thành độc lập, không phải phủ nhận tình thân.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Buông một vai trò hoặc kỳ vọng cũ để dành chỗ cho sự phát triển chân thật hơn.", ["growth_lost_direction"], []),
            },
        },
        "reversed": {
            "valence": -0.35, "nuance": "RESISTANCE", "concepts": ["UNCERTAINTY", "EXPECTATIONS"], "supporting": ["INNER_CONFLICT", "ACCEPTANCE"],
            "tags": ["lingering", "fear_of_leaving", "in_between"],
            "core": "Trạng thái lưỡng lự giữa muốn rời đi và ngại thay đổi, dễ quay lại điều đã biết là mỏi.",
            "boundaries": ["Ở lại thêm để quan sát không luôn là sai lầm."],
            "forbidden": ["Không chỉ trích người dùng vì chưa dám quyết định."],
            "ctx": {
                "GENERAL": ("Xác định xem bạn đang ở lại vì còn giá trị thật hay chỉ vì sợ khoảng trống phía trước.", [], []),
                "LOVE": ("Sự do dự giữa tiếp tục thử lại và dừng lại cần một tiêu chí rõ ràng hơn thay vì chờ cảm xúc tự đổi.", ["love_reconciliation", "love_breakup"], []),
                "CAREER": ("Nỗi ngại bắt đầu lại khiến bạn giữ công việc chưa phù hợp; thử tìm hiểu song song sẽ giảm bớt áp lực.", ["career_pivot"], []),
                "FAMILY": ("Khó tách khỏi kỳ vọng của gia đình dễ tạo cảm giác vừa muốn tự chủ vừa áy náy.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Dám gọi tên điều bạn đang cố níu kéo giúp giảm bớt sự giằng co trong tâm trí.", ["growth_lost_direction"], []),
            },
        },
    },
    {
        "card_id": "swords_03", "name_en": "Three of Swords", "arcana": "MINOR", "suit": "SWORDS", "rank": 3, "element": "AIR",
        "symbolism": [
            ("sym_swords_03_heart", "Ba thanh kiếm xuyên qua biểu tượng trái tim giữa màn mưa.", "Cảm giác tổn thương rõ rệt khi sự thật hoặc lời nói chạm vào điều nhạy cảm."),
            ("sym_swords_03_rain", "Những đám mây xám và cơn mưa đều phía sau.", "Cơn buồn cần được giải tỏa tự nhiên trước khi trời sáng dần."),
        ],
        "upright": {
            "valence": -0.75, "concepts": ["ACCEPTANCE", "EMOTIONAL_AWARENESS"], "supporting": ["SELF_COMPASSION", "COMMUNICATION"],
            "tags": ["heartache", "disappointment", "painful_truth"],
            "core": "Nỗi đau hoặc thất vọng rõ nét do sự thật khó nghe, hiểu nhầm hoặc chia xa.",
            "boundaries": ["Không khẳng định sẽ xảy ra phản bội hoặc tan vỡ vĩnh viễn."],
            "forbidden": ["Không quy kết đối phương có ý định xấu."],
            "ctx": {
                "GENERAL": ("Gọi tên đúng điều làm bạn đau giúp tránh dồn nén cảm xúc sang những chuyện khác.", [], []),
                "LOVE": ("Cảm giác chạnh lòng hoặc tổn thương trong lời nói cần thời gian lắng dịu trước khi đối thoại giải quyết.", ["love_conflict", "love_breakup"], []),
                "CAREER": ("Một lời góp ý thẳng hoặc kết quả chưa như ý có thể chạm vào lòng tự trọng; giữ khoảng nghỉ trước khi phản hồi.", ["career_colleague_conflict", "career_job_search"], []),
                "FAMILY": ("Sự khác biệt hoặc lời nói vô tình giữa người thân có thể gây đau lâu hơn vẻ ngoài của cuộc cãi vã.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Cho phép nỗi buồn được hiện diện trung thực thay vì dùng suy nghĩ tích cực gượng ép.", ["growth_sadness"], []),
            },
        },
        "reversed": {
            "valence": 0.20, "nuance": "RECOVERY", "concepts": ["RECOVERY", "LETTING_GO"], "supporting": ["RECONCILIATION", "SELF_COMPASSION"],
            "tags": ["healing", "forgiveness", "softening_pain"],
            "core": "Cảm giác tổn thương đang dịu dần khi bạn sẵn sàng nhìn nhận và xử lý từ bên trong.",
            "boundaries": ["Không ép buộc phải tha thứ ngay nếu vẫn còn cần thời gian."],
            "forbidden": ["Không khẳng định mọi tổn thương đã biến mất hoàn toàn."],
            "ctx": {
                "GENERAL": ("Áp lực cảm xúc đang hạ nhiệt; từng bước nhỏ chăm sóc lại tinh thần sẽ giúp lấy lại sự vững vàng.", [], []),
                "LOVE": ("Mở ra khả năng hạ cái tôi để lắng nghe lại, hoặc nhẹ nhàng buông dần những lời tự trách sau chia xa.", ["love_reconciliation", "love_breakup"], []),
                "CAREER": ("Giảm bớt cảm giác nặng nề từ góp ý cũ, giữ lại phần bài học thực tế cho những lần thử tiếp theo.", ["career_interview", "career_colleague_conflict"], []),
                "FAMILY": ("Sự căng thẳng cũ có dấu hiệu nguôi ngoai, thuận lợi để bắt đầu lại câu chuyện bằng giọng điệu ôn hòa.", ["family_reconciliation"], []),
                "PERSONAL_GROWTH": ("Tập ngừng lặp lại những câu chuyện gây đau cũ để năng lượng được dành cho hiện tại.", ["growth_crisis_recovery", "growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "swords_09", "name_en": "Nine of Swords", "arcana": "MINOR", "suit": "SWORDS", "rank": 9, "element": "AIR",
        "symbolism": [
            ("sym_swords_09_swords", "Chín thanh kiếm xếp song song trên nền tường tối.", "Vòng lặp suy nghĩ dồn dập khiến nỗi lo trở nên lớn hơn thực tế."),
            ("sym_swords_09_blanket", "Tấm chăn nhiều họa tiết ấm áp phủ quanh người ngồi.", "Cơ thể vẫn đang ở trong không gian có thể nương tựa dù tâm trí bất an."),
        ],
        "upright": {
            "valence": -0.70, "concepts": ["UNCERTAINTY", "EMOTIONAL_AWARENESS"], "supporting": ["GROUNDING", "REST"],
            "tags": ["worry", "rumination", "mental_fatigue"],
            "core": "Vòng lặp lo âu trong suy nghĩ, dễ phóng đại kịch bản xấu nhất khi mệt mỏi.",
            "boundaries": ["Không chẩn đoán rối loạn lo âu hay mất ngủ lâm sàng."],
            "forbidden": ["Không khẳng định điều người dùng đang lo sẽ thực sự xảy ra."],
            "ctx": {
                "GENERAL": ("Tách rõ điều đã thực sự xảy ra với điều bạn đang lo xa giúp tâm trí giảm bớt tải nặng.", [], []),
                "LOVE": ("Suy diễn quá nhiều từ những chi tiết nhỏ dễ làm bạn mệt mỏi hơn cả thực trạng mối quan hệ.", ["love_long_distance", "love_conflict"], []),
                "CAREER": ("Áp lực sợ sai sót hoặc sợ không kịp kỳ vọng thường tăng mạnh vào lúc thiếu nghỉ ngơi.", ["career_interview", "career_job_search"], []),
                "FAMILY": ("Lo lắng quá mức cho người thân nhưng giữ trong lòng dễ khiến bạn căng thẳng khi trao đổi.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Đưa suy nghĩ ra giấy và chọn một việc kiểm soát được giúp cắt bớt vòng lặp tự dằn vặt.", ["growth_sadness"], []),
            },
        },
        "reversed": {
            "valence": 0.15, "nuance": "RELEASE", "concepts": ["RECOVERY", "CLARITY"], "supporting": ["SELF_COMPASSION", "MUTUAL_SUPPORT"],
            "tags": ["relief", "reality_check", "reaching_out"],
            "core": "Nỗi lo dần hạ nhiệt khi bạn kiểm chứng lại bằng thực tế hoặc chia sẻ thành lời.",
            "boundaries": ["Không tự ý bỏ qua nhu cầu hỗ trợ chuyên môn nếu căng thẳng kéo dài."],
            "forbidden": ["Không hứa mọi vấn đề sẽ tự biến mất ngay lập tức."],
            "ctx": {
                "GENERAL": ("Khi nỗi lo được nhìn thẳng vào ánh sáng thực tế, nó thường bớt đáng sợ hơn lúc nghĩ thầm một mình.", [], []),
                "LOVE": ("Một cuộc trao đổi rõ ràng giúp giải tỏa bớt các giả định bi quan vốn chỉ nằm trong suy nghĩ.", ["love_reconciliation", "love_long_distance"], []),
                "CAREER": ("Chia nhỏ đầu việc và đối chiếu dữ kiện thực tế giúp bạn lấy lại quyền chủ động thay vì sợ mơ hồ.", ["career_job_search"], []),
                "FAMILY": ("Chia sẻ thật về điều đang làm bạn lo có thể nhận lại sự cảm thông bất ngờ từ người thân.", ["family_reconciliation"], []),
                "PERSONAL_GROWTH": ("Bước đầu thoát khỏi thói quen tự trách về những lỗi nhỏ đã qua.", ["growth_crisis_recovery"], []),
            },
        },
    },
    {
        "card_id": "swords_13", "name_en": "Queen of Swords", "arcana": "MINOR", "suit": "SWORDS", "rank": 13, "element": "AIR",
        "symbolism": [
            ("sym_swords_13_sword", "Thanh kiếm thẳng đứng giơ cao giữa nền trời sáng.", "Khả năng suy xét mạch lạc và giữ nguyên tắc công bằng."),
            ("sym_swords_13_hand", "Bàn tay còn lại mở ra như mời đối thoại.", "Sự thẳng thắn vẫn đi kèm tinh thần lắng nghe khi có ranh giới rõ ràng."),
        ],
        "upright": {
            "valence": 0.55, "concepts": ["CLARITY", "BOUNDARIES"], "supporting": ["INDEPENDENCE", "COMMUNICATION"],
            "tags": ["discernment", "honesty", "fairness"],
            "core": "Sự tỉnh táo, thẳng thắn và khả năng thiết lập ranh giới công bằng.",
            "boundaries": ["Rõ ràng không đồng nghĩa với lạnh lùng hay gay gắt."],
            "forbidden": ["Không khuyến khích cắt đứt quan hệ mà thiếu đối thoại."],
            "ctx": {
                "GENERAL": ("Phân biệt rành mạch giữa sự kiện thực tế và cảm xúc nhất thời giúp quyết định công bằng hơn.", [], []),
                "LOVE": ("Nói rõ nhu cầu và giới hạn tôn trọng nhau giúp tránh hiểu lầm kéo dài trong mối quan hệ.", ["love_conflict", "love_reconciliation"], []),
                "CAREER": ("Tập trung vào tiêu chí chuyên môn, lập luận ngắn gọn và phản hồi thẳng thắn trên tinh thần xây dựng.", ["career_colleague_conflict", "career_interview"], []),
                "FAMILY": ("Giữ ranh giới bình tĩnh trước khác biệt quan điểm giúp bảo vệ sự tôn trọng đôi bên.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Trung thực với chính mình về điều gì đang hợp và không hợp, dù sự thật hơi khó nghe.", ["growth_lost_direction"], []),
            },
        },
        "reversed": {
            "valence": -0.45, "nuance": "IMBALANCE", "concepts": ["INNER_CONFLICT", "EMOTIONAL_AWARENESS"], "supporting": ["SELF_COMPASSION", "VULNERABILITY"],
            "tags": ["defensiveness", "sharp_words", "guardedness"],
            "core": "Nguy cơ phản ứng quá sắc bén hoặc dựng hàng rào phòng thủ cứng để che giấu tổn thương.",
            "boundaries": ["Không gán nhãn người dùng là người cay nghiệt."],
            "forbidden": ["Không suy đoán ác ý từ người khác."],
            "ctx": {
                "GENERAL": ("Khi quá mệt mỏi, cách nói thẳng dễ trở thành gay gắt; dịu lại một chút sẽ giúp thông điệp dễ đón nhận hơn.", [], []),
                "LOVE": ("Phòng thủ quá cứng có thể khiến người thiện chí khó tiếp cận; thử chia sẻ nỗi lo phía dưới lời nói sắc.", ["love_conflict", "love_breakup"], []),
                "CAREER": ("Tránh đánh giá quá khắt khe bản thân hoặc đồng nghiệp khi cảm xúc đang căng thẳng.", ["career_colleague_conflict"], []),
                "FAMILY": ("Giữ lập trường riêng là cần thiết nhưng nên tránh giọng điệu tranh thắng thua với người thân.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Dịu dàng hơn với những phần chưa hoàn hảo của bản thân thay vì tự phê phán liên tục.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "pentacles_05", "name_en": "Five of Pentacles", "arcana": "MINOR", "suit": "PENTACLES", "rank": 5, "element": "EARTH",
        "symbolism": [
            ("sym_pentacles_05_snow", "Hai người đi giữa trời tuyết lạnh bên ngoài bức tường đá.", "Cảm giác thiếu thốn hoặc cô lập tạm thời trong giai đoạn khó khăn."),
            ("sym_pentacles_05_window", "Khung cửa kính sáng ấm phía trên cao.", "Sự hỗ trợ vẫn tồn tại gần hơn bạn nghĩ nếu chịu ngẩng lên tìm kiếm."),
        ],
        "upright": {
            "valence": -0.65, "concepts": ["MUTUAL_SUPPORT", "RESOURCE_MANAGEMENT"], "supporting": ["SELF_COMPASSION", "VULNERABILITY"],
            "tags": ["scarcity", "isolation", "hardship"],
            "core": "Cảm giác thiếu hụt nguồn lực hoặc cô lập tạm thời khi phải xoay xở một mình.",
            "boundaries": ["Không đưa lời khuyên tài chính hay khẳng định phá sản."],
            "forbidden": ["Không khẳng định người dùng sắp rơi vào khủng hoảng tiền bạc."],
            "ctx": {
                "GENERAL": ("Thừa nhận khi mình đang thiếu điểm tựa và chủ động tìm sự giúp đỡ phù hợp thay vì cố gồng.", [], []),
                "LOVE": ("Cảm giác xa cách hoặc thiếu an toàn cảm xúc cần được chia sẻ trực tiếp thay vì chịu đựng im lặng.", ["love_long_distance", "love_conflict"], []),
                "CAREER": ("Khi nỗ lực chưa mang lại hồi đáp hoặc nguồn lực hạn chế, chia sẻ gánh nặng và nhờ góp ý thực tế rất hữu ích.", ["career_job_search"], []),
                "FAMILY": ("Đừng ngại bày tỏ nhu cầu được quan tâm hoặc hỗ trợ khi bạn cảm thấy đang phải tự lo quá nhiều.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Giá trị bản thân không bị thu hẹp chỉ vì một giai đoạn khó khăn hoặc thiếu hụt tạm thời.", ["growth_sadness"], []),
            },
        },
        "reversed": {
            "valence": 0.35, "nuance": "RECOVERY", "concepts": ["RECOVERY", "TRUST"], "supporting": ["STABILITY", "MUTUAL_SUPPORT"],
            "tags": ["support_found", "stabilizing", "turning_corner"],
            "core": "Giai đoạn chật vật bắt đầu có lối mở khi bạn nhận ra hoặc đón nhận sự hỗ trợ sẵn có.",
            "boundaries": ["Sự hồi phục đến dần qua các bước thực tế, không đột biến."],
            "forbidden": ["Không cam kết thu nhập tăng chắc chắn."],
            "ctx": {
                "GENERAL": ("Tinh thần chủ động hỏi han và sắp xếp lại nguồn lực giúp giảm bớt cảm giác bị mắc kẹt.", [], []),
                "LOVE": ("Hai người bắt đầu bớt cô đơn trong mối quan hệ khi chịu lắng nghe và giúp nhau qua giai đoạn khó.", ["love_reconciliation"], []),
                "CAREER": ("Các bước điều chỉnh thực tế và việc tìm người hướng dẫn giúp bạn lấy lại nhịp ổn định dần.", ["career_job_search", "career_pivot"], []),
                "FAMILY": ("Mở lòng đón nhận thiện chí giúp đỡ từ gia đình có thể làm giảm bớt áp lực bạn đang mang.", ["family_reconciliation"], []),
                "PERSONAL_GROWTH": ("Bắt đầu thoát khỏi tư duy khan hiếm để ghi nhận những nguồn lực nhỏ nhưng thực tế đang có.", ["growth_crisis_recovery"], []),
            },
        },
    },
    {
        "card_id": "pentacles_08", "name_en": "Eight of Pentacles", "arcana": "MINOR", "suit": "PENTACLES", "rank": 8, "element": "EARTH",
        "symbolism": [
            ("sym_pentacles_08_craft", "Người thợ cúi đầu chăm chú chạm khắc từng đồng tiền đều đặn.", "Sự tiến bộ bền bỉ qua thực hành có chủ đích từng chi tiết nhỏ."),
            ("sym_pentacles_08_wall", "Các đồng tiền đã hoàn thiện treo gọn trên vách đá phía sau.", "Kết quả tích lũy dần trở thành bằng chứng cụ thể cho năng lực."),
        ],
        "upright": {
            "valence": 0.70, "concepts": ["DISCIPLINE", "CONSISTENCY"], "supporting": ["PATIENCE", "STABILITY"],
            "tags": ["craftsmanship", "practice", "dedication"],
            "core": "Sự tiến bộ vững chắc đến từ việc kiên trì rèn luyện kỹ năng từng bước đều đặn.",
            "boundaries": ["Cần phân biệt rèn luyện có chủ đích với làm việc quá sức thiếu hướng."],
            "forbidden": ["Không hứa hẹn chắc chắn thăng chức hoặc đậu phỏng vấn."],
            "ctx": {
                "GENERAL": ("Chọn một việc cốt lõi và làm đều mỗi ngày hiệu quả hơn ôm nhiều mục tiêu cùng lúc.", [], []),
                "LOVE": ("Quan hệ bền vững được xây từ những thói quen quan tâm nhỏ lặp lại chân thành hằng ngày.", ["love_proposal", "love_long_distance"], []),
                "CAREER": ("Giai đoạn thích hợp để củng cố tay nghề, hoàn thiện sản phẩm mẫu hoặc chỉnh lại hồ sơ năng lực cho cụ thể hơn.", ["career_job_search", "career_interview", "career_promotion"], ["Đối chiếu ba yêu cầu chính của vị trí với kinh nghiệm hoặc dự án thực tế đã làm."]),
                "FAMILY": ("Dành thời gian đều đặn nhưng vừa sức cho sinh hoạt chung giúp gắn kết gia đình tự nhiên.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Kỷ luật nhẹ nhàng mỗi ngày giúp xây dựng lòng tự tin có cơ sở thực tế.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.35, "nuance": "IMBALANCE", "concepts": ["EXPECTATIONS", "BALANCE"], "supporting": ["REST", "PRIORITIZATION"],
            "tags": ["perfectionism", "burnout", "tedium"],
            "core": "Nguy cơ sa vào cầu toàn tiểu tiết, làm việc lặp lại thiếu hướng hoặc kiệt sức vì thiếu nghỉ.",
            "boundaries": ["Chững lại không phủ nhận kỹ năng bạn đã xây được."],
            "forbidden": ["Không nói người dùng chọn sai nghề."],
            "ctx": {
                "GENERAL": ("Xem lại liệu nỗ lực hiện tại có đang đặt đúng chỗ hay chỉ đang bận rộn theo quán tính.", [], []),
                "LOVE": ("Quá tập trung vào việc sửa lỗi từng chút dễ làm mất đi sự tự nhiên và ấm áp giữa hai người.", ["love_conflict"], []),
                "CAREER": ("Cẩn trọng với kiểu làm đi làm lại thiếu mục tiêu rõ ràng hoặc sợ chưa hoàn hảo nên trì hoãn gửi đi.", ["career_job_search", "career_promotion"], []),
                "FAMILY": ("Áp đặt tiêu chuẩn quá cao trong việc nhà dễ khiến cả bạn lẫn người thân đều thấy mệt.", ["family_disagreement"], []),
                "PERSONAL_GROWTH": ("Chấp nhận mức đủ tốt để tiếp tục học thay vì đợi bản thân hoàn hảo mới hành động.", ["growth_sadness"], []),
            },
        },
    },
    {
        "card_id": "pentacles_09", "name_en": "Nine of Pentacles", "arcana": "MINOR", "suit": "PENTACLES", "rank": 9, "element": "EARTH",
        "symbolism": [
            ("sym_pentacles_09_garden", "Khu vườn trĩu quả được chăm chút kỹ lưỡng quanh nhân vật.", "Thành quả độc lập được gây dựng qua thời gian và sự kỷ luật."),
            ("sym_pentacles_09_bird", "Chú chim đậu điềm tĩnh trên bàn tay có găng bảo vệ.", "Sự tự chủ đi đôi với khả năng tận hưởng bình yên một cách vững chãi."),
        ],
        "upright": {
            "valence": 0.85, "concepts": ["INDEPENDENCE", "RECOGNITION"], "supporting": ["STABILITY", "SELF_TRUST"],
            "tags": ["self_reliance", "abundance", "poise"],
            "core": "Sự tự chủ vững vàng và khả năng ghi nhận thành quả do chính mình vun đắp.",
            "boundaries": ["Tự lập không đồng nghĩa phải từ chối mọi sự sẻ chia."],
            "forbidden": ["Không bảo đảm giàu có hay tự do tài chính."],
            "ctx": {
                "GENERAL": ("Ghi nhận chặng đường đã đi được và tận hưởng khoảng bình yên mà kỷ luật của bạn tạo ra.", [], []),
                "LOVE": ("Khi mỗi người đều có nền tảng cá nhân vững vàng, sự gắn bó trở thành lựa chọn tự nguyện và lành mạnh hơn.", ["love_first_date", "love_proposal"], []),
                "CAREER": ("Thành quả của năng lực tự quản lý và làm việc độc lập thể hiện rõ qua độ tin cậy của công việc bạn hoàn thành.", ["career_promotion", "career_interview"], []),
                "FAMILY": ("Giữ sự vững vàng cá nhân giúp bạn hỗ trợ người thân bình tĩnh mà không bị cuốn theo áp lực chung.", ["family_celebration", "family_care_distance"], []),
                "PERSONAL_GROWTH": ("Tin tưởng hơn vào khả năng tự chăm sóc và đưa ra quyết định của chính mình.", ["growth_new_start"], []),
            },
        },
        "reversed": {
            "valence": -0.30, "nuance": "INTERNALIZATION", "concepts": ["SELF_TRUST", "MUTUAL_SUPPORT"], "supporting": ["BOUNDARIES", "EXPECTATIONS"],
            "tags": ["self_doubt", "over_reliance", "pressure_to_perform"],
            "core": "Cảm giác thiếu vững chắc bên trong dù bề ngoài vẫn cố tỏ ra tự lập và ổn thỏa.",
            "boundaries": ["Cần hỗ trợ không làm giảm giá trị tự chủ của bạn."],
            "forbidden": ["Không dự đoán thất bại tài chính."],
            "ctx": {
                "GENERAL": ("Kiểm tra lại xem bạn có đang đánh giá giá trị bản thân quá nặng theo vẻ ngoài hoặc thành tích.", [], []),
                "LOVE": ("Tránh gồng mình tỏ ra không cần ai quan tâm; chia sẻ nhu cầu thật sẽ giúp kết nối chân thành hơn.", ["love_conflict", "love_reconciliation"], []),
                "CAREER": ("Cân nhắc lại mức độ phụ thuộc vào sự công nhận bên ngoài để giữ nhịp phát triển bền vững.", ["career_promotion", "career_job_search"], []),
                "FAMILY": ("Áp lực phải luôn là điểm tựa mạnh mẽ cho gia đình đôi khi khiến bạn giấu đi sự mệt mỏi của mình.", ["family_care_distance"], []),
                "PERSONAL_GROWTH": ("Tự hỏi điều gì giúp bạn cảm thấy đủ đầy thật sự thay vì chạy theo chuẩn mực người khác.", ["growth_sadness"], []),
            },
        },
    },
]


def load_base_concepts():
    d = json.loads((ROOT_TAROT / "concepts.json").read_text(encoding="utf-8"))
    concepts = d["concepts"]
    contradicts_map = {
        "BEGINNING": ["COMPLETION"],
        "COMPLETION": ["BEGINNING"],
        "REST": ["DISCIPLINE"],
        "INDEPENDENCE": ["MUTUAL_SUPPORT"],
    }
    return [
        {
            "id": c["id"],
            "label_vi": c["label_vi"],
            "related": c.get("related", []),
            "contradicts": contradicts_map.get(c["id"], []),
        }
        for c in concepts
    ]


def load_scenarios():
    d = json.loads((ROOT_TAROT / "scenarios.json").read_text(encoding="utf-8"))
    scens = list(d["scenarios"])
    existing = {s["id"] for s in scens}
    extras = [
        ("growth_crisis_recovery", "PERSONAL_GROWTH", "Vượt biến cố", "Ghi nhận sức bền sau giai đoạn khó khăn và tái lập ổn định từng bước."),
        ("growth_new_start", "PERSONAL_GROWTH", "Khởi đầu mới", "Sẵn sàng thử nghiệm thói quen hoặc định hướng sống mới một cách thực tế."),
        ("growth_lost_direction", "PERSONAL_GROWTH", "Mất phương hướng", "Sắp xếp lại ưu tiên và lắng nghe điều có ý nghĩa với bản thân lúc này."),
    ]
    for sid, cat, lbl, fr in extras:
        if sid not in existing:
            scens.append({"id": sid, "category": cat, "label_vi": lbl, "framing_vi": fr})
    return scens


def load_spreads():
    return json.loads((ROOT_TAROT / "spreads.json").read_text(encoding="utf-8"))["spreads"]


def build_pilot():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    approved_art = load_approved_artwork_ids()

    cards_out, sem_out, sym_out, ctx_out = [], [], [], []
    for c in PILOT_CARDS:
        cid = c["card_id"]
        art_ver = "APPROVED_CARTAVIA_ARTWORK_V1" if cid in approved_art else "TRADITIONAL_RWS_REFERENCE"
        src_ref = "CARTAVIA Renaissance Deck V1 (Approved)" if cid in approved_art else "Traditional Rider-Waite-Smith Symbolic Reference (Artwork Pending)"
        sym_ids = [s[0] for s in c["symbolism"]]
        cards_out.append({
            "card_id": cid,
            "name_en": c["name_en"],
            "arcana": c["arcana"],
            "suit": c["suit"],
            "rank": c["rank"],
            "element": c["element"],
            "artwork_id": cid,
            "symbolism_ids": sym_ids,
        })
        for sid, vdesc, smean in c["symbolism"]:
            sym_out.append({
                "symbol_id": sid,
                "card_id": cid,
                "visual_description": vdesc,
                "symbolic_meaning": smean,
                "applicable_concepts": c["upright"]["concepts"][:2],
                "source_reference": src_ref,
                "artwork_version": art_ver,
            })
        for ori_key, ori_label in (("upright", "UPRIGHT"), ("reversed", "REVERSED")):
            od = c[ori_key]
            sem_out.append({
                "card_id": cid,
                "orientation": ori_label,
                "core_meaning": od["core"],
                "core_concepts": od["concepts"],
                "supporting_concepts": od["supporting"],
                "semantic_tags": od["tags"],
                "emotional_valence": od["valence"],
                "interpretation_boundaries": od["boundaries"],
                "forbidden_inferences": od["forbidden"],
                "reversed_nuance_type": od.get("nuance"),
            })
            for focus, (meaning, scens, exs) in od["ctx"].items():
                ev_reqs = []
                if cid == "wands_08" and ori_label == "REVERSED" and focus == "LOVE":
                    ev_reqs = ["TEXT_COMMUNICATION"]
                elif cid == "major_00" and ori_label == "UPRIGHT" and focus == "LOVE":
                    ev_reqs = ["NEW_CONNECTION"]
                elif cid == "pentacles_08" and ori_label == "UPRIGHT" and focus == "CAREER":
                    ev_reqs = ["JOB_APPLICATION"]
                ctx_out.append({
                    "card_id": cid,
                    "orientation": ori_label,
                    "focus": focus,
                    "meaning": meaning,
                    "applicable_scenarios": scens,
                    "excluded_scenarios": [],
                    "optional_examples": exs,
                    "evidence_requirements": ev_reqs,
                    "review_status": "PILOT_DRAFT",
                })

    concepts_out = load_base_concepts()
    scenarios_out = load_scenarios()
    spreads_out = load_spreads()

    relationships_out = [
        {
            "relationship_id": "REL_V3_TOWER_STAR_UU",
            "source_card_id": "major_16", "target_card_id": "major_17",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "SUPPORTS_RECOVERY",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"],
            "applicable_focus": ["GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH"],
            "supporting_concepts": ["TRANSFORMATION", "RECOVERY", "TRUST"],
            "synthesis_hint": "Sự xáo trộn từ The Tower tạo khoảng trống cần thiết để The Star gợi mở hướng hồi phục thực tế.",
            "exclusions": [], "priority": 95,
        },
        {
            "relationship_id": "REL_V3_3SWORDS_STAR_UU",
            "source_card_id": "swords_03", "target_card_id": "major_17",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "SUPPORTS_RECOVERY",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"],
            "applicable_focus": ["GENERAL", "LOVE", "FAMILY", "PERSONAL_GROWTH"],
            "supporting_concepts": ["ACCEPTANCE", "RECOVERY", "SELF_COMPASSION"],
            "synthesis_hint": "Three of Swords thừa nhận nỗi buồn trung thực, trong khi The Star giữ điểm tựa hy vọng để hồi phục dần.",
            "exclusions": [], "priority": 92,
        },
        {
            "relationship_id": "REL_V3_2CUPS_QSWORDS_UU",
            "source_card_id": "cups_02", "target_card_id": "swords_13",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "BALANCES",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"],
            "applicable_focus": ["LOVE", "CAREER", "FAMILY", "GENERAL"],
            "supporting_concepts": ["CONNECTION", "BOUNDARIES", "COMMUNICATION"],
            "synthesis_hint": "Two of Cups mang lại thiện chí gắn kết, còn Queen of Swords giúp giữ sự minh bạch và ranh giới công bằng.",
            "exclusions": [], "priority": 88,
        },
        {
            "relationship_id": "REL_V3_5CUPS_8CUPS_UU",
            "source_card_id": "cups_05", "target_card_id": "cups_08",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "TRANSFORMS",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE"],
            "applicable_focus": ["LOVE", "CAREER", "PERSONAL_GROWTH", "GENERAL"],
            "supporting_concepts": ["ACCEPTANCE", "LETTING_GO", "TRANSITION"],
            "synthesis_hint": "Five of Cups đi qua nỗi tiếc nuối còn Eight of Cups gợi mở bước chuyển sang điều phù hợp hơn.",
            "exclusions": [], "priority": 90,
        },
        {
            "relationship_id": "REL_V3_10WANDS_4SWORDS_UU",
            "source_card_id": "wands_10", "target_card_id": "swords_04",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "BALANCES",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE", "MIND_BODY_SPIRIT"],
            "applicable_focus": ["CAREER", "FAMILY", "PERSONAL_GROWTH", "GENERAL"],
            "supporting_concepts": ["RESPONSIBILITY", "REST", "BALANCE"],
            "synthesis_hint": "Ten of Wands phản ánh áp lực ôm đồm, còn Four of Swords nhắc ưu tiên nghỉ ngơi để giữ sức bền.",
            "exclusions": [], "priority": 91,
        },
        {
            "relationship_id": "REL_V3_8PENT_7PENT_UU",
            "source_card_id": "pentacles_08", "target_card_id": "pentacles_07",
            "source_orientation": "UPRIGHT", "target_orientation": "UPRIGHT",
            "relationship_type": "COMPLEMENTS",
            "applicable_spreads": ["THREE_CARD_FLOW", "SITUATION_CHALLENGE_ADVICE"],
            "applicable_focus": ["CAREER", "PERSONAL_GROWTH", "GENERAL"],
            "supporting_concepts": ["DISCIPLINE", "PATIENCE", "CONSISTENCY"],
            "synthesis_hint": "Eight of Pentacles chú trọng rèn kỹ năng mỗi ngày, còn Seven of Pentacles gợi ý dừng lại đánh giá kết quả thực tế.",
            "exclusions": [], "priority": 89,
        },
    ]

    files_map = {
        "cards.json": {"schema_version": "3.0.0", "cards": cards_out},
        "card_semantics.json": {"schema_version": "3.0.0", "semantics": sem_out},
        "card_symbolism.json": {"schema_version": "3.0.0", "symbolism": sym_out},
        "contextual_meanings.json": {"schema_version": "3.0.0", "contextual_meanings": ctx_out},
        "concepts.json": {"schema_version": "3.0.0", "concepts": concepts_out},
        "relationships.json": {"schema_version": "3.0.0", "relationships": relationships_out},
        "scenarios.json": {"schema_version": "3.0.0", "scenarios": scenarios_out},
        "spreads.json": {"schema_version": "3.0.0", "spreads": spreads_out},
        "narrative_rules.json": {"schema_version": "3.0.0", "rules": []},
        "suggested_actions_vi.json": {"schema_version": "3.0.0", "actions": []},
        "reflection_prompts_vi.json": {"schema_version": "3.0.0", "prompts": []},
        "transitions_vi.json": {"schema_version": "3.0.0", "transitions": []},
    }

    hashes = {}
    for fname, payload in files_map.items():
        fp = OUT_DIR / fname
        txt = json.dumps(payload, indent=2, ensure_ascii=False) + "\n"
        fp.write_text(txt, encoding="utf-8")
        hashes[fname] = hashlib.sha256(txt.encode("utf-8")).hexdigest()

    manifest = {
        "schema_version": "3.0.0",
        "knowledge_base_version": "3.0.0-pilot16",
        "deck_id": "cartavia_renaissance_editorial_v1",
        "language": "vi",
        "card_count": len(cards_out),
        "semantics_count": len(sem_out),
        "contextual_meanings_count": len(ctx_out),
        "symbolism_count": len(sym_out),
        "concepts_count": len(concepts_out),
        "relationships_count": len(relationships_out),
        "files": {k: k for k in files_map},
        "hashes_sha256": hashes,
        "review_status": "PILOT_DRAFT",
        "pilot_only": True,
    }
    (OUT_DIR / "manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"BUILT G4.11 pilot_16: cards={len(cards_out)}, semantics={len(sem_out)}, ctx={len(ctx_out)}, symbolism={len(sym_out)}, rels={len(relationships_out)}")


if __name__ == "__main__":
    build_pilot()
