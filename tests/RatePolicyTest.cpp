#include "../app/src/main/cpp/video/rate_policy.hpp"
#include <cassert>
#include <iostream>
int main() {
    using bink_rate_policy::earlyFloor83Candidate;
    assert(earlyFloor83Candidate(880,721,42310212,35646280));
    assert(earlyFloor83Candidate(100,80,10000,8300));
    assert(!earlyFloor83Candidate(100,79,10000,9000));
    assert(!earlyFloor83Candidate(100,80,10000,8299));
    assert(!earlyFloor83Candidate(0,0,10000,9000));
    assert(!earlyFloor83Candidate(100,80,0,0));
    std::cout << "Early floor 83 policy tests PASS\n";
}
