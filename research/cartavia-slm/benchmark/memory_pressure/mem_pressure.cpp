#include <atomic>
#include <chrono>
#include <csignal>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <iostream>
#include <sstream>
#include <string>
#include <sys/mman.h>
#include <thread>
#include <unistd.h>
#include <vector>

static std::atomic<bool> g_stop{false};

static void handle_signal(int) {
    g_stop.store(true);
}

static long read_mem_available_kb() {
    std::ifstream f("/proc/meminfo");
    std::string line;
    while (std::getline(f, line)) {
        if (line.rfind("MemAvailable:", 0) == 0) {
            std::istringstream iss(line.substr(13));
            long kb = 0;
            iss >> kb;
            return kb;
        }
    }
    return -1;
}

static long read_self_pss_kb() {
    std::ifstream f("/proc/self/smaps_rollup");
    std::string line;
    while (std::getline(f, line)) {
        if (line.rfind("Pss:", 0) == 0) {
            std::istringstream iss(line.substr(4));
            long kb = 0;
            iss >> kb;
            return kb;
        }
    }
    return -1;
}

int main(int argc, char** argv) {
    long target_avail_mb = 1500;
    long max_alloc_mb = 4096;
    long step_mb = 32;
    long safety_floor_mb = 550;
    int max_runtime_sec = 180;
    std::string ready_flag_path;

    for (int i = 1; i < argc; ++i) {
        std::string arg = argv[i];
        if (arg == "--target-avail-mb" && i + 1 < argc) target_avail_mb = std::atol(argv[++i]);
        else if (arg == "--max-alloc-mb" && i + 1 < argc) max_alloc_mb = std::atol(argv[++i]);
        else if (arg == "--step-mb" && i + 1 < argc) step_mb = std::atol(argv[++i]);
        else if (arg == "--safety-floor-mb" && i + 1 < argc) safety_floor_mb = std::atol(argv[++i]);
        else if (arg == "--max-runtime-sec" && i + 1 < argc) max_runtime_sec = std::atoi(argv[++i]);
        else if (arg == "--ready-file" && i + 1 < argc) ready_flag_path = argv[++i];
    }

    std::signal(SIGINT, handle_signal);
    std::signal(SIGTERM, handle_signal);

    const long page_size = sysconf(_SC_PAGESIZE);
    const long start_avail_kb = read_mem_available_kb();
    std::vector<std::pair<void*, size_t>> blocks;

    auto release_all = [&]() {
        for (auto& b : blocks) {
            munmap(b.first, b.second);
        }
        blocks.clear();
    };

    long allocated_mb = 0;
    std::string term_reason = "completed";
    const auto t_start = std::chrono::steady_clock::now();

    while (!g_stop.load()) {
        long cur_avail_kb = read_mem_available_kb();
        long cur_avail_mb = cur_avail_kb / 1024;
        if (cur_avail_mb <= safety_floor_mb) {
            term_reason = "watchdog_safety_floor_pre_alloc";
            break;
        }
        if (cur_avail_mb <= target_avail_mb) {
            break;
        }
        if (allocated_mb >= max_alloc_mb) {
            term_reason = "max_alloc_reached";
            break;
        }
        long step_now_mb = std::min(step_mb, std::max(8L, cur_avail_mb - target_avail_mb));
        if (step_now_mb <= 0) break;
        size_t bytes = static_cast<size_t>(step_now_mb) * 1024ULL * 1024ULL;
        void* ptr = mmap(nullptr, bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
        if (ptr == MAP_FAILED) {
            term_reason = "mmap_failed";
            break;
        }
        volatile uint8_t* p = static_cast<volatile uint8_t*>(ptr);
        for (size_t off = 0; off < bytes; off += static_cast<size_t>(page_size)) {
            p[off] = static_cast<uint8_t>((off / page_size) & 0xFF);
        }
        blocks.emplace_back(ptr, bytes);
        allocated_mb += step_now_mb;
        std::this_thread::sleep_for(std::chrono::milliseconds(50));
    }

    const long achieved_avail_kb = read_mem_available_kb();
    const long resident_pss_kb = read_self_pss_kb();

    if (!ready_flag_path.empty()) {
        std::ofstream rf(ready_flag_path);
        rf << achieved_avail_kb / 1024 << "\n";
    }

    // Watchdog idle loop (zero CPU-intensive memory touching during inference)
    while (!g_stop.load()) {
        auto elapsed = std::chrono::duration_cast<std::chrono::seconds>(
            std::chrono::steady_clock::now() - t_start).count();
        if (elapsed >= max_runtime_sec) {
            term_reason = "max_runtime_exceeded";
            break;
        }
        long cur_avail_mb = read_mem_available_kb() / 1024;
        if (cur_avail_mb > 0 && cur_avail_mb < safety_floor_mb) {
            term_reason = "watchdog_safety_floor_idle";
            break;
        }
        std::this_thread::sleep_for(std::chrono::milliseconds(250));
    }

    const long final_pss_kb = read_self_pss_kb();
    release_all();
    const long post_release_avail_kb = read_mem_available_kb();

    std::cout << "{"
              << "\"target_avail_mb\":" << target_avail_mb << ","
              << "\"start_avail_mb\":" << (start_avail_kb / 1024) << ","
              << "\"achieved_avail_mb\":" << (achieved_avail_kb / 1024) << ","
              << "\"allocated_mb\":" << allocated_mb << ","
              << "\"resident_pss_mb\":" << (resident_pss_kb / 1024) << ","
              << "\"final_pss_mb\":" << (final_pss_kb / 1024) << ","
              << "\"post_release_avail_mb\":" << (post_release_avail_kb / 1024) << ","
              << "\"termination_reason\":\"" << term_reason << "\""
              << "}" << std::endl;
    return 0;
}
