package gym.services;

import gym.models.Member;
import gym.models.Trainer;
import gym.storage.FileRepository;

import java.io.IOException;
import java.util.List;

public final class PeopleService {
    @FunctionalInterface
    public interface DeletionCheck {
        boolean test(String id) throws IOException;
    }

    private final FileRepository<Member> memberRepository;
    private final FileRepository<Trainer> trainerRepository;
    private final List<Member> members;
    private final List<Trainer> trainers;
    private DeletionCheck hasActiveMembership = id -> false;
    private DeletionCheck hasUpcomingSession = id -> false;
    private DeletionCheck trainerHasUpcomingSession = id -> false;

    public PeopleService(FileRepository<Member> memberRepository, FileRepository<Trainer> trainerRepository)
            throws IOException {
        this.memberRepository = memberRepository;
        this.trainerRepository = trainerRepository;
        this.members = memberRepository.load();
        this.trainers = trainerRepository.load();
    }

    public void setDeletionChecks(DeletionCheck hasActiveMembership, DeletionCheck hasUpcomingSession,
                                  DeletionCheck trainerHasUpcomingSession) {
        this.hasActiveMembership = hasActiveMembership;
        this.hasUpcomingSession = hasUpcomingSession;
        this.trainerHasUpcomingSession = trainerHasUpcomingSession;
    }

    public List<Member> listMembers() { return List.copyOf(members); }
    public List<Trainer> listTrainers() { return List.copyOf(trainers); }

    public Member requireMember(String id) {
        return members.stream().filter(value -> value.getMemberId().equalsIgnoreCase(id))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Member not found: " + id));
    }

    public Trainer requireTrainer(String id) {
        return trainers.stream().filter(value -> value.getTrainerId().equalsIgnoreCase(id))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Trainer not found: " + id));
    }

    public boolean memberExists(String id) {
        return members.stream().anyMatch(value -> value.getMemberId().equalsIgnoreCase(id));
    }

    public Member addMember(String name, String email, String phone) throws IOException {
        Member member = new Member(Ids.create("MEM"), name, email, phone);
        members.add(member);
        memberRepository.save(members);
        return member;
    }

    public void updateMember(String id, String name, String email, String phone) throws IOException {
        requireMember(id).update(name, email, phone);
        memberRepository.save(members);
    }

    public void deleteMember(String id) throws IOException {
        Member member = requireMember(id);
        if (hasActiveMembership.test(id)) throw new IllegalStateException("Cannot delete a member with an active subscription.");
        if (hasUpcomingSession.test(id)) throw new IllegalStateException("Cannot delete a member with an upcoming session.");
        members.remove(member);
        memberRepository.save(members);
    }

    public List<Member> searchMembers(String query) {
        String normalized = query.toLowerCase();
        return members.stream().filter(member -> member.getMemberId().toLowerCase().contains(normalized)
                || member.getName().toLowerCase().contains(normalized)).toList();
    }

    public Trainer addTrainer(String name, String email, String phone, String specialty) throws IOException {
        Trainer trainer = new Trainer(Ids.create("TRN"), name, email, phone, specialty);
        trainers.add(trainer);
        trainerRepository.save(trainers);
        return trainer;
    }

    public void updateTrainer(String id, String name, String email, String phone, String specialty)
            throws IOException {
        requireTrainer(id).update(name, email, phone, specialty);
        trainerRepository.save(trainers);
    }

    public void deleteTrainer(String id) throws IOException {
        Trainer trainer = requireTrainer(id);
        if (trainerHasUpcomingSession.test(id)) {
            throw new IllegalStateException("Cannot delete a trainer with an upcoming scheduled session.");
        }
        trainers.remove(trainer);
        trainerRepository.save(trainers);
    }

    public List<Trainer> searchTrainers(String query) {
        String normalized = query.toLowerCase();
        return trainers.stream().filter(trainer -> trainer.getTrainerId().toLowerCase().contains(normalized)
                || trainer.getName().toLowerCase().contains(normalized)).toList();
    }
}
